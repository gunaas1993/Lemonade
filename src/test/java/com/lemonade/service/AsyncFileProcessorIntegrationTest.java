package com.lemonade.service;

import com.lemonade.model.JobStatus;
import com.lemonade.model.Word;
import com.lemonade.repository.WordRepository;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsyncFileProcessorIntegrationTest {

    @Mock
    private WordRepository wordRepository;

    @Mock
    private JobService jobService;

    @InjectMocks
    private AsyncFileProcessor asyncFileProcessor;

    private HttpServer server;
    private int serverPort;

    @BeforeEach
    void setUp() throws IOException {
        ReflectionTestUtils.setField(asyncFileProcessor, "dbBatchSize", 5000);
        ReflectionTestUtils.setField(asyncFileProcessor, "logIntervalLines", 10000);
        
        serverPort = findAvailablePort();
        server = HttpServer.create(new InetSocketAddress(serverPort), 0);
        server.setExecutor(null);
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void processFileAsync_withSimpleText_processesCorrectly() throws InterruptedException {
        String content = "hello world hello";
        setupServerEndpoint("/test.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/test.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).updateJobStatus(jobId, JobStatus.PROCESSING);
        verify(jobService).markJobCompleted(jobId, 3L, 2);
        
        ArgumentCaptor<Word> wordCaptor = ArgumentCaptor.forClass(Word.class);
        verify(wordRepository, times(2)).save(wordCaptor.capture());
        
        List<Word> savedWords = wordCaptor.getAllValues();
        assertThat(savedWords).hasSize(2);
    }

    @Test
    void processFileAsync_withMultipleWords_countsCorrectly() {
        String content = "hello world hello world hello";
        setupServerEndpoint("/multiword.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/multiword.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 5L, 2);
    }

    @Test
    void processFileAsync_withNewlinesAndTabs_parsesCorrectly() {
        String content = "hello\nworld\thello\ntest";
        setupServerEndpoint("/formatted.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/formatted.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 4L, 3);
    }

    @Test
    void processFileAsync_withPunctuation_normalizesProperly() {
        String content = "Hello, World! Hello.";
        setupServerEndpoint("/punctuated.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/punctuated.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 3L, 2);
    }

    @Test
    void processFileAsync_withLargeContent_processesinBatches() {
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 6000; i++) {
            content.append("word").append(i % 100).append(" ");
        }
        setupServerEndpoint("/large.txt", content.toString());
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/large.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(any(), any(), any());
        verify(wordRepository, atLeastOnce()).save(any(Word.class));
    }

    @Test
    void processFileAsync_withExistingWords_accumulates() {
        String content = "hello world";
        setupServerEndpoint("/existing.txt", content);
        
        Word existingHello = Word.builder()
                .id(1L)
                .word("hello")
                .frequency(10L)
                .build();
        
        when(wordRepository.findByWord("hello")).thenReturn(Optional.of(existingHello));
        when(wordRepository.findByWord("world")).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/existing.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        ArgumentCaptor<Word> wordCaptor = ArgumentCaptor.forClass(Word.class);
        verify(wordRepository, times(2)).save(wordCaptor.capture());
        
        List<Word> savedWords = wordCaptor.getAllValues();
        Word updatedHello = savedWords.stream()
                .filter(w -> "hello".equals(w.getWord()))
                .findFirst()
                .orElse(null);
        
        assertThat(updatedHello).isNotNull();
        assertThat(updatedHello.getFrequency()).isEqualTo(11L);
    }

    @Test
    void processFileAsync_withEmptyFile_handlesGracefully() {
        setupServerEndpoint("/empty.txt", "");
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/empty.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 0L, 0);
    }

    @Test
    void processFileAsync_withOnlyWhitespace_handlesGracefully() {
        setupServerEndpoint("/whitespace.txt", "   \n\t  \n  ");
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/whitespace.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 0L, 0);
    }

    @Test
    void processFileAsync_withNumbersAndSpecialChars_filtersOut() {
        String content = "hello123 world456 test!@#";
        setupServerEndpoint("/special.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/special.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 3L, 3);
    }

    @Test
    void processFileAsync_withWordsAcrossChunkBoundaries_handlesCorrectly() {
        String longWord = "a".repeat(100);
        String content = longWord + " test " + longWord;
        setupServerEndpoint("/chunk.txt", content);
        
        when(wordRepository.findByWord(anyString())).thenReturn(Optional.empty());
        
        UUID jobId = UUID.randomUUID();
        String fileUrl = "http://localhost:" + serverPort + "/chunk.txt";
        
        asyncFileProcessor.processFileAsync(jobId, fileUrl);
        
        verify(jobService).markJobCompleted(jobId, 3L, 2);
    }

    private void setupServerEndpoint(String path, String content) {
        server.createContext(path, new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                byte[] response = content.getBytes();
                exchange.sendResponseHeaders(200, response.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response);
                }
            }
        });
    }

    private int findAvailablePort() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            return 8888;
        }
    }
}
