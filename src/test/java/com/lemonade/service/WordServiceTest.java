package com.lemonade.service;

import com.lemonade.model.InputType;
import com.lemonade.model.Job;
import com.lemonade.model.JobStatus;
import com.lemonade.model.Word;
import com.lemonade.model.dto.ProcessResponse;
import com.lemonade.model.dto.WordFrequencyResponse;
import com.lemonade.repository.WordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WordServiceTest {

    @Mock
    private WordRepository wordRepository;

    @Mock
    private JobService jobService;

    @Mock
    private AsyncFileProcessor asyncFileProcessor;

    @InjectMocks
    private WordService wordService;

    private Word testWord;

    @BeforeEach
    void setUp() {
        testWord = Word.builder()
                .id(1L)
                .word("hello")
                .frequency(5L)
                .build();
    }

    @Test
    void getWordFrequency_whenWordExists_returnsFrequency() {
        when(wordRepository.findByWord("hello")).thenReturn(Optional.of(testWord));

        WordFrequencyResponse response = wordService.getWordFrequency("hello");

        assertThat(response.getWord()).isEqualTo("hello");
        assertThat(response.getFrequency()).isEqualTo(5L);
        verify(wordRepository).findByWord("hello");
    }

    @Test
    void getWordFrequency_whenWordDoesNotExist_returnsZeroFrequency() {
        when(wordRepository.findByWord("unknown")).thenReturn(Optional.empty());

        WordFrequencyResponse response = wordService.getWordFrequency("unknown");

        assertThat(response.getWord()).isEqualTo("unknown");
        assertThat(response.getFrequency()).isEqualTo(0L);
        verify(wordRepository).findByWord("unknown");
    }

    @Test
    void getWordFrequency_normalizesWordBeforeLookup() {
        when(wordRepository.findByWord("hello")).thenReturn(Optional.of(testWord));

        WordFrequencyResponse response = wordService.getWordFrequency("HELLO!");

        assertThat(response.getWord()).isEqualTo("hello");
        verify(wordRepository).findByWord("hello");
    }

    @Test
    void processText_processesSingleWord() {
        ProcessResponse response = wordService.processText("hello");

        assertThat(response.getMessage()).isEqualTo("Processed successfully");
        assertThat(response.getTotalWordsProcessed()).isEqualTo(1L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(1);
        verify(asyncFileProcessor).batchUpsertWords(anyMap());
    }

    @Test
    void processText_processesMultipleWords() {
        ProcessResponse response = wordService.processText("hello world hello");

        assertThat(response.getTotalWordsProcessed()).isEqualTo(3L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(2);
        verify(asyncFileProcessor).batchUpsertWords(anyMap());
    }

    @Test
    void processText_normalizesCaseAndPunctuation() {
        ProcessResponse response = wordService.processText("Hello, World! HELLO.");

        assertThat(response.getTotalWordsProcessed()).isEqualTo(3L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(2);
        verify(asyncFileProcessor).batchUpsertWords(anyMap());
    }

    @Test
    void processText_handlesMultipleWhitespaceTypes() {
        ProcessResponse response = wordService.processText("hello\tworld\nhello");

        assertThat(response.getTotalWordsProcessed()).isEqualTo(3L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(2);
    }

    @Test
    void processText_removesNumbersAndSpecialCharacters() {
        ProcessResponse response = wordService.processText("test123 hello! @world# 456");

        assertThat(response.getTotalWordsProcessed()).isEqualTo(3L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(3);
    }

    @Test
    void processText_handlesEmptyString() {
        ProcessResponse response = wordService.processText("");

        assertThat(response.getTotalWordsProcessed()).isEqualTo(0L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(0);
    }

    @Test
    void processText_handlesNullString() {
        ProcessResponse response = wordService.processText(null);

        assertThat(response.getTotalWordsProcessed()).isEqualTo(0L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(0);
    }

    @Test
    void processFileUrl_createsJobAndStartsAsyncProcessing() {
        UUID jobId = UUID.randomUUID();
        Job mockJob = Job.builder()
                .id(jobId)
                .status(JobStatus.PENDING)
                .inputType(InputType.FILE_URL)
                .inputValue("https://example.com/file.txt")
                .build();

        when(jobService.createJob(InputType.FILE_URL, "https://example.com/file.txt"))
                .thenReturn(mockJob);

        ProcessResponse response = wordService.processFileUrl("https://example.com/file.txt");

        assertThat(response.getMessage()).contains("Job created");
        assertThat(response.getJobId()).isEqualTo(jobId);
        assertThat(response.getStatus()).isEqualTo("PENDING");
        
        verify(jobService).createJob(InputType.FILE_URL, "https://example.com/file.txt");
        verify(asyncFileProcessor).processFileAsync(jobId, "https://example.com/file.txt");
    }
}
