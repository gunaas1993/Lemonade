package com.lemonade.service;

import com.lemonade.exception.FileProcessingException;
import com.lemonade.model.JobStatus;
import com.lemonade.model.Word;
import com.lemonade.repository.WordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsyncFileProcessorTest {

    @Mock
    private WordRepository wordRepository;

    @Mock
    private JobService jobService;

    @InjectMocks
    private AsyncFileProcessor asyncFileProcessor;

    private UUID testJobId;

    @BeforeEach
    void setUp() {
        testJobId = UUID.randomUUID();
        ReflectionTestUtils.setField(asyncFileProcessor, "dbBatchSize", 5000);
        ReflectionTestUtils.setField(asyncFileProcessor, "logIntervalLines", 10000);
    }

    @Test
    void processFileAsync_withInvalidUrl_marksJobAsFailed() {
        String invalidUrl = "invalid-url";

        assertThatThrownBy(() -> asyncFileProcessor.processFileAsync(testJobId, invalidUrl))
                .isInstanceOf(FileProcessingException.class);

        verify(jobService).updateJobStatus(testJobId, JobStatus.PROCESSING);
        verify(jobService).markJobFailed(any(UUID.class), anyString());
        verify(jobService, never()).markJobCompleted(any(), any(), any());
    }

    @Test
    void batchUpsertWords_createsNewWord() {
        Map<String, Long> wordCounts = new HashMap<>();
        wordCounts.put("hello", 5L);

        when(wordRepository.findByWord("hello")).thenReturn(Optional.empty());

        asyncFileProcessor.batchUpsertWords(wordCounts);

        ArgumentCaptor<Word> wordCaptor = ArgumentCaptor.forClass(Word.class);
        verify(wordRepository).save(wordCaptor.capture());
        
        Word savedWord = wordCaptor.getValue();
        assertThat(savedWord.getWord()).isEqualTo("hello");
        assertThat(savedWord.getFrequency()).isEqualTo(5L);
    }

    @Test
    void batchUpsertWords_updatesExistingWord() {
        Map<String, Long> wordCounts = new HashMap<>();
        wordCounts.put("hello", 5L);

        Word existingWord = Word.builder()
                .id(1L)
                .word("hello")
                .frequency(10L)
                .build();

        when(wordRepository.findByWord("hello")).thenReturn(Optional.of(existingWord));

        asyncFileProcessor.batchUpsertWords(wordCounts);

        ArgumentCaptor<Word> wordCaptor = ArgumentCaptor.forClass(Word.class);
        verify(wordRepository).save(wordCaptor.capture());
        
        Word savedWord = wordCaptor.getValue();
        assertThat(savedWord.getWord()).isEqualTo("hello");
        assertThat(savedWord.getFrequency()).isEqualTo(15L);
    }

    @Test
    void batchUpsertWords_handlesMultipleWords() {
        Map<String, Long> wordCounts = new HashMap<>();
        wordCounts.put("hello", 5L);
        wordCounts.put("world", 3L);

        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());

        asyncFileProcessor.batchUpsertWords(wordCounts);

        verify(wordRepository, times(2)).findByWord(anyString());
        verify(wordRepository, times(2)).save(any(Word.class));
    }

    @Test
    void batchUpsertWords_handlesEmptyMap() {
        Map<String, Long> wordCounts = new HashMap<>();

        asyncFileProcessor.batchUpsertWords(wordCounts);

        verify(wordRepository, never()).findByWord(anyString());
        verify(wordRepository, never()).save(any(Word.class));
    }

    @Test
    void batchUpsertWords_accumulatesFrequenciesCorrectly() {
        Map<String, Long> wordCounts = new HashMap<>();
        wordCounts.put("test", 100L);

        Word existingWord = Word.builder()
                .id(1L)
                .word("test")
                .frequency(50L)
                .build();

        when(wordRepository.findByWord("test")).thenReturn(Optional.of(existingWord));

        asyncFileProcessor.batchUpsertWords(wordCounts);

        ArgumentCaptor<Word> wordCaptor = ArgumentCaptor.forClass(Word.class);
        verify(wordRepository).save(wordCaptor.capture());
        
        assertThat(wordCaptor.getValue().getFrequency()).isEqualTo(150L);
    }
}
