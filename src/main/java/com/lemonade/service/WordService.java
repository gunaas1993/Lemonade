package com.lemonade.service;

import com.lemonade.model.InputType;
import com.lemonade.model.Job;
import com.lemonade.model.JobStatus;
import com.lemonade.model.Word;
import com.lemonade.model.dto.ProcessResponse;
import com.lemonade.model.dto.WordFrequencyResponse;
import com.lemonade.repository.WordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Service for word processing and frequency retrieval.
 * 
 * <p>This service handles two types of word processing:
 * <ul>
 *   <li>Synchronous: Direct text input, returns immediately after processing</li>
 *   <li>Asynchronous: File URL input, delegates to AsyncFileProcessor and returns job ID</li>
 * </ul>
 * 
 * <p>Word normalization rules:
 * <ul>
 *   <li>Convert to lowercase for case-insensitive counting</li>
 *   <li>Remove all punctuation and special characters</li>
 *   <li>Split on any whitespace (spaces, tabs, newlines)</li>
 *   <li>Filter out empty strings</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WordService {

    private final WordRepository wordRepository;
    private final JobService jobService;
    private final AsyncFileProcessor asyncFileProcessor;

    /**
     * Pattern to remove all non-letter, non-whitespace characters.
     * Example: "hello!" -> "hello", "test123" -> "test"
     * Removes: punctuation, numbers, special characters
     * Preserves: letters and whitespace for subsequent splitting
     */
    private static final Pattern WORD_PATTERN = Pattern.compile("[^a-z\\s]+");

    /**
     * Pattern to split text on any whitespace characters.
     * Matches: spaces, tabs, newlines, carriage returns, etc.
     */
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    /**
     * Retrieves the frequency count for a specific word.
     * 
     * <p>The word is normalized before lookup to ensure case-insensitive matching.
     * If the word doesn't exist in the database, returns frequency of 0.
     * 
     * @param word the word to query (will be normalized)
     * @return response containing the word and its frequency count
     */
    @Transactional(readOnly = true)
    public WordFrequencyResponse getWordFrequency(String word) {
        String normalizedWord = normalizeWord(word);
        
        Word wordEntity = wordRepository.findByWord(normalizedWord)
                .orElse(Word.builder().word(normalizedWord).frequency(0L).build());
        
        return WordFrequencyResponse.builder()
                .word(normalizedWord)
                .frequency(wordEntity.getFrequency())
                .build();
    }

    /**
     * Processes text synchronously and returns results immediately.
     * 
     * <p>Processing steps:
     * <ol>
     *   <li>Extract and normalize all words from the text</li>
     *   <li>Count frequency of each unique word</li>
     *   <li>Persist counts to database (accumulates with existing counts)</li>
     *   <li>Return statistics about processed words</li>
     * </ol>
     * 
     * @param text the text content to process
     * @return response with processing statistics
     */
    public ProcessResponse processText(String text) {
        log.info("Processing text synchronously");
        
        List<String> words = extractAndNormalizeWords(text);
        Map<String, Long> wordCounts = countWords(words);
        
        asyncFileProcessor.batchUpsertWords(wordCounts);
        
        return ProcessResponse.builder()
                .message("Processed successfully")
                .totalWordsProcessed((long) words.size())
                .uniqueWordsProcessed(wordCounts.size())
                .build();
    }

    /**
     * Initiates asynchronous processing of a file from a URL.
     * 
     * <p>Creates a job and delegates actual processing to AsyncFileProcessor.
     * Returns immediately with a job ID that can be used to track progress.
     * 
     * @param fileUrl URL of the file to process
     * @return response with job ID and PENDING status
     */
    public ProcessResponse processFileUrl(String fileUrl) {
        log.info("Starting async processing for file URL: {}", fileUrl);
        
        Job job = jobService.createJob(InputType.FILE_URL, fileUrl);
        asyncFileProcessor.processFileAsync(job.getId(), fileUrl);
        
        return ProcessResponse.builder()
                .message("Job created. Processing file asynchronously.")
                .jobId(job.getId())
                .status(JobStatus.PENDING.name())
                .build();
    }

    /**
     * Extracts and normalizes words from text.
     * 
     * <p>Normalization process:
     * <ol>
     *   <li>Convert to lowercase for case-insensitive counting</li>
     *   <li>Remove all punctuation and special characters (keep only letters and spaces)</li>
     *   <li>Split on any whitespace (spaces, tabs, newlines)</li>
     *   <li>Filter out empty strings</li>
     * </ol>
     * 
     * <p>Examples:
     * <pre>
     * "Hello, World!" -> ["hello", "world"]
     * "test123 foo" -> ["test", "foo"]
     * "multiple   spaces" -> ["multiple", "spaces"]
     * </pre>
     * 
     * @param text the input text to process
     * @return list of normalized words
     */
    private List<String> extractAndNormalizeWords(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        
        String normalized = text.toLowerCase();
        normalized = WORD_PATTERN.matcher(normalized).replaceAll("");
        
        return Arrays.stream(WHITESPACE_PATTERN.split(normalized))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Normalizes a single word for consistent storage and lookup.
     * 
     * <p>Applied transformations:
     * <ul>
     *   <li>Convert to lowercase</li>
     *   <li>Remove punctuation and special characters</li>
     *   <li>Trim whitespace</li>
     * </ul>
     * 
     * @param word the word to normalize
     * @return normalized word (lowercase, letters only)
     */
    private String normalizeWord(String word) {
        if (word == null || word.isEmpty()) {
            return "";
        }
        
        String normalized = word.toLowerCase();
        normalized = WORD_PATTERN.matcher(normalized).replaceAll("");
        return normalized.trim();
    }

    /**
     * Counts the frequency of each unique word in a list.
     * 
     * <p>Uses stream grouping to create a frequency map.
     * Example: ["hello", "world", "hello"] -> {"hello": 2, "world": 1}
     * 
     * @param words list of words to count
     * @return map of word to frequency count
     */
    private Map<String, Long> countWords(List<String> words) {
        return words.stream()
                .collect(Collectors.groupingBy(
                    word -> word,
                    Collectors.counting()
                ));
    }
}
