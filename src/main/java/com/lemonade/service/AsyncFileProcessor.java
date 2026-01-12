package com.lemonade.service;

import com.lemonade.exception.FileProcessingException;
import com.lemonade.model.JobStatus;
import com.lemonade.model.Word;
import com.lemonade.repository.WordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Service responsible for asynchronous file processing.
 * 
 * <p>This service handles large file processing (up to 15GB) by:
 * <ul>
 *   <li>Streaming files in fixed-size chunks to avoid memory issues</li>
 *   <li>Accumulating word frequencies in memory using ConcurrentHashMap</li>
 *   <li>Persisting results in batches only after complete file processing</li>
 * </ul>
 * 
 * <p>The chunk-based approach safely handles edge cases like:
 * <ul>
 *   <li>Files with very long lines or no newlines</li>
 *   <li>Words split across chunk boundaries</li>
 *   <li>Malformed data without proper word delimiters</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncFileProcessor {

    private final WordRepository wordRepository;
    private final JobService jobService;

    @Value("${app.word.db-batch-size:5000}")
    private int dbBatchSize;

    @Value("${app.word.log-interval-lines:10000}")
    private int logIntervalLines;

    /**
     * Size of buffer for reading file chunks.
     * 8KB provides good balance between memory usage and I/O efficiency.
     */
    private static final int CHUNK_SIZE = 8192;

    /**
     * Maximum allowed word length before truncation.
     * Prevents memory exhaustion from malformed files without word boundaries.
     */
    private static final int MAX_WORD_LENGTH = 1000;

    /**
     * Character multiplier for progress logging interval.
     * Used to calculate: logIntervalLines * 50 ≈ 500KB between logs.
     */
    private static final int CHARS_PER_LOG_INTERVAL = 50;

    /**
     * Processes a file from URL asynchronously.
     * 
     * <p>Processing workflow:
     * <ol>
     *   <li>Update job status to PROCESSING</li>
     *   <li>Stream file content in chunks and accumulate word frequencies</li>
     *   <li>After streaming completes, persist all words to database in batches</li>
     *   <li>Mark job as COMPLETED or FAILED based on outcome</li>
     * </ol>
     * 
     * @param jobId unique identifier for this processing job
     * @param fileUrl URL of the file to process
     */
    @Async("fileProcessingExecutor")
    @Transactional
    public void processFileAsync(UUID jobId, String fileUrl) {
        log.info("Job {}: Starting async file processing from URL: {}", jobId, fileUrl);
        
        try {
            jobService.updateJobStatus(jobId, JobStatus.PROCESSING);
            
            ConcurrentHashMap<String, Long> wordFrequencyMap = new ConcurrentHashMap<>();
            AtomicLong totalWordsProcessed = new AtomicLong(0);
            AtomicLong charsProcessed = new AtomicLong(0);
            
            log.info("Job {}: Beginning file streaming and word extraction", jobId);
            
            URL url = new URL(fileUrl);
            try (InputStream inputStream = url.openStream();
                 InputStreamReader isr = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
                 BufferedReader reader = new BufferedReader(isr)) {
                
                processFileInChunks(reader, jobId, wordFrequencyMap, totalWordsProcessed, charsProcessed);
            }
            
            long finalTotalWords = totalWordsProcessed.get();
            long finalCharsProcessed = charsProcessed.get();
            int uniqueWords = wordFrequencyMap.size();
            
            log.info("Job {}: File streaming completed - Chars processed: {}, Total words: {}, Unique words: {}",
                jobId, finalCharsProcessed, finalTotalWords, uniqueWords);
            
            persistWordsInBatches(jobId, wordFrequencyMap);
            
            jobService.markJobCompleted(jobId, finalTotalWords, uniqueWords);
            
            log.info("Job {}: Processing completed successfully", jobId);
            
        } catch (IOException e) {
            String errorMessage = "Failed to download or process file: " + e.getMessage();
            log.error("Job {} failed: {}", jobId, errorMessage, e);
            jobService.markJobFailed(jobId, errorMessage);
            throw new FileProcessingException(errorMessage, e);
        } catch (Exception e) {
            String errorMessage = "Unexpected error during file processing: " + e.getMessage();
            log.error("Job {} failed: {}", jobId, errorMessage, e);
            jobService.markJobFailed(jobId, errorMessage);
            throw new FileProcessingException(errorMessage, e);
        }
    }

    /**
     * Processes file content in fixed-size chunks to safely handle large files.
     * 
     * <p>This method reads the file in 8KB chunks and extracts words character by character.
     * Words split across chunk boundaries are automatically handled by carrying over
     * the word builder state between chunks.
     * 
     * <p>Why chunk-based reading?
     * - Line-based reading (readLine) would fail for files with very long lines or no newlines
     * - Chunk-based approach guarantees constant memory usage regardless of file structure
     * - Only 8KB + longest word (~100 bytes average) in memory at any time
     * 
     * @param reader the BufferedReader for the file stream
     * @param jobId the UUID of the processing job for logging
     * @param wordFrequencyMap concurrent map to accumulate word counts
     * @param totalWordsProcessed counter for total words found
     * @param charsProcessed counter for total characters read
     * @throws IOException if file reading fails
     */
    private void processFileInChunks(BufferedReader reader, 
                                     UUID jobId,
                                     ConcurrentHashMap<String, Long> wordFrequencyMap,
                                     AtomicLong totalWordsProcessed,
                                     AtomicLong charsProcessed) throws IOException {
        
        char[] buffer = new char[CHUNK_SIZE];
        StringBuilder wordBuilder = new StringBuilder(100);
        int charsRead;
        long lastLogChars = 0;
        
        while ((charsRead = reader.read(buffer)) != -1) {
            
            for (int i = 0; i < charsRead; i++) {
                char c = buffer[i];
                charsProcessed.incrementAndGet();
                
                if (Character.isLetter(c)) {
                    wordBuilder.append(Character.toLowerCase(c));
                    
                    if (wordBuilder.length() > MAX_WORD_LENGTH) {
                        log.warn("Job {}: Word exceeds {} characters, likely malformed data. Processing and truncating.", 
                            jobId, MAX_WORD_LENGTH);
                        processWord(wordBuilder.toString(), wordFrequencyMap, totalWordsProcessed);
                        wordBuilder.setLength(0);
                    }
                } 
                else if (wordBuilder.length() > 0) {
                    processWord(wordBuilder.toString(), wordFrequencyMap, totalWordsProcessed);
                    wordBuilder.setLength(0);
                }
            }
            
            long currentChars = charsProcessed.get();
            if (currentChars - lastLogChars >= logIntervalLines * CHARS_PER_LOG_INTERVAL) {
                long megabytesProcessed = currentChars / 1_000_000;
                log.info("Job {}: Streaming progress - Processed {} MB, {} total words, {} unique words",
                    jobId, megabytesProcessed, totalWordsProcessed.get(), wordFrequencyMap.size());
                lastLogChars = currentChars;
            }
        }
        
        if (wordBuilder.length() > 0) {
            processWord(wordBuilder.toString(), wordFrequencyMap, totalWordsProcessed);
        }
    }

    /**
     * Processes a single word by adding it to the frequency map.
     * 
     * <p>Uses ConcurrentHashMap.merge() for thread-safe atomic increment.
     * The merge operation combines the new count (1L) with any existing count.
     * 
     * @param word the word to process (already normalized to lowercase)
     * @param wordFrequencyMap map storing word frequencies
     * @param totalWordsProcessed counter to increment for statistics
     */
    private void processWord(String word, 
                            ConcurrentHashMap<String, Long> wordFrequencyMap,
                            AtomicLong totalWordsProcessed) {
        if (!word.isEmpty()) {
            wordFrequencyMap.merge(word, 1L, Long::sum);
            totalWordsProcessed.incrementAndGet();
        }
    }

    /**
     * Persists accumulated word frequencies to database in batches.
     * 
     * <p>Batch processing strategy:
     * <ul>
     *   <li>Splits all words into batches of configurable size (default 5000)</li>
     *   <li>Each batch is persisted in a single transaction</li>
     *   <li>Logs progress after each batch for observability</li>
     * </ul>
     * 
     * <p>Why batch at the end instead of during streaming?
     * <ul>
     *   <li>Consistency: All-or-nothing persistence (if streaming fails, nothing saved)</li>
     *   <li>Performance: Fewer database round-trips</li>
     *   <li>Accuracy: Complete word counts available before any DB writes</li>
     * </ul>
     * 
     * @param jobId the processing job ID for logging
     * @param wordCounts map of word frequencies to persist
     */
    private void persistWordsInBatches(UUID jobId, ConcurrentHashMap<String, Long> wordCounts) {
        if (wordCounts.isEmpty()) {
            log.warn("Job {}: No words to persist", jobId);
            return;
        }
        
        List<Map.Entry<String, Long>> entries = new ArrayList<>(wordCounts.entrySet());
        int totalWords = entries.size();
        int totalBatches = (int) Math.ceil((double) totalWords / dbBatchSize);
        
        log.info("Job {}: Starting database persistence - Total unique words: {}, Batch size: {}, Total batches: {}", 
            jobId, totalWords, dbBatchSize, totalBatches);
        
        for (int i = 0; i < entries.size(); i += dbBatchSize) {
            int batchNumber = (i / dbBatchSize) + 1;
            int endIndex = Math.min(i + dbBatchSize, entries.size());
            
            List<Map.Entry<String, Long>> batch = entries.subList(i, endIndex);
            Map<String, Long> batchMap = batch.stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            
            batchUpsertWords(batchMap);
            
            log.info("Job {}: Persisted batch {}/{} ({} words)", 
                jobId, batchNumber, totalBatches, batch.size());
        }
        
        log.info("Job {}: Database persistence completed - Total unique words persisted: {}", 
            jobId, totalWords);
    }

    /**
     * Upserts a batch of words to the database.
     * 
     * <p>For each word:
     * <ul>
     *   <li>If word exists: increment its frequency by the provided count</li>
     *   <li>If word is new: insert it with the provided count</li>
     * </ul>
     * 
     * <p>This method is public to allow WordService to use it for synchronous text processing.
     * 
     * @param wordCounts map of words and their counts to upsert
     */
    @Transactional
    public void batchUpsertWords(Map<String, Long> wordCounts) {
        if (wordCounts.isEmpty()) {
            return;
        }
        
        wordCounts.forEach(this::upsertWord);
        
        log.debug("Batch upserted {} unique words", wordCounts.size());
    }

    /**
     * Upserts a single word to the database.
     * 
     * <p>Implementation details:
     * <ul>
     *   <li>Check if word already exists in database</li>
     *   <li>If exists: add count to existing frequency</li>
     *   <li>If new: create new Word entity with given frequency</li>
     * </ul>
     * 
     * @param word the normalized word to upsert
     * @param count the frequency count to add
     */
    private void upsertWord(String word, Long count) {
        Optional<Word> existingWord = wordRepository.findByWord(word);
        
        if (existingWord.isPresent()) {
            Word wordEntity = existingWord.get();
            wordEntity.setFrequency(wordEntity.getFrequency() + count);
            wordRepository.save(wordEntity);
        } else {
            Word newWord = Word.builder()
                    .word(word)
                    .frequency(count)
                    .build();
            wordRepository.save(newWord);
        }
    }
}
