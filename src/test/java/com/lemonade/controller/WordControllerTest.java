package com.lemonade.controller;

import com.lemonade.exception.InvalidRequestException;
import com.lemonade.model.JobStatus;
import com.lemonade.model.dto.ProcessRequest;
import com.lemonade.model.dto.ProcessResponse;
import com.lemonade.model.dto.WordFrequencyResponse;
import com.lemonade.service.WordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WordControllerTest {

    @Mock
    private WordService wordService;

    @InjectMocks
    private WordController wordController;

    @Test
    void processWords_withText_returnsOkStatus() {
        ProcessRequest request = new ProcessRequest();
        request.setText("hello world");

        ProcessResponse serviceResponse = ProcessResponse.builder()
                .message("Processed successfully")
                .totalWordsProcessed(2L)
                .uniqueWordsProcessed(2)
                .build();

        when(wordService.processText("hello world")).thenReturn(serviceResponse);

        ResponseEntity<ProcessResponse> response = wordController.processWords(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getTotalWordsProcessed()).isEqualTo(2L);
        verify(wordService).processText("hello world");
    }

    @Test
    void processWords_withFileUrl_returnsAcceptedStatus() {
        ProcessRequest request = new ProcessRequest();
        request.setFileUrl("https://example.com/file.txt");

        ProcessResponse serviceResponse = ProcessResponse.builder()
                .message("Job created")
                .jobId(UUID.randomUUID())
                .status(JobStatus.PENDING.name())
                .build();

        when(wordService.processFileUrl("https://example.com/file.txt")).thenReturn(serviceResponse);

        ResponseEntity<ProcessResponse> response = wordController.processWords(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getJobId()).isNotNull();
        verify(wordService).processFileUrl("https://example.com/file.txt");
    }

    @Test
    void processWords_withNeitherTextNorFileUrl_throwsException() {
        ProcessRequest request = new ProcessRequest();

        assertThatThrownBy(() -> wordController.processWords(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Must provide either 'text' or 'fileUrl'");

        verify(wordService, never()).processText(anyString());
        verify(wordService, never()).processFileUrl(anyString());
    }

    @Test
    void processWords_withBothTextAndFileUrl_throwsException() {
        ProcessRequest request = new ProcessRequest();
        request.setText("hello world");
        request.setFileUrl("https://example.com/file.txt");

        assertThatThrownBy(() -> wordController.processWords(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Must provide only one");

        verify(wordService, never()).processText(anyString());
        verify(wordService, never()).processFileUrl(anyString());
    }

    @Test
    void processWords_withEmptyText_throwsException() {
        ProcessRequest request = new ProcessRequest();
        request.setText("");

        assertThatThrownBy(() -> wordController.processWords(request))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void processWords_withEmptyFileUrl_throwsException() {
        ProcessRequest request = new ProcessRequest();
        request.setFileUrl("");

        assertThatThrownBy(() -> wordController.processWords(request))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void getWordFrequency_returnsFrequency() {
        WordFrequencyResponse serviceResponse = WordFrequencyResponse.builder()
                .word("hello")
                .frequency(10L)
                .build();

        when(wordService.getWordFrequency("hello")).thenReturn(serviceResponse);

        ResponseEntity<WordFrequencyResponse> response = wordController.getWordFrequency("hello");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getWord()).isEqualTo("hello");
        assertThat(response.getBody().getFrequency()).isEqualTo(10L);
        verify(wordService).getWordFrequency("hello");
    }

    @Test
    void getWordFrequency_withNonExistentWord_returnsZeroFrequency() {
        WordFrequencyResponse serviceResponse = WordFrequencyResponse.builder()
                .word("unknown")
                .frequency(0L)
                .build();

        when(wordService.getWordFrequency("unknown")).thenReturn(serviceResponse);

        ResponseEntity<WordFrequencyResponse> response = wordController.getWordFrequency("unknown");

        assertThat(response.getBody().getFrequency()).isEqualTo(0L);
    }
}
