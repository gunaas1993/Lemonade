package com.lemonade.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void handleJobNotFoundException_returns404() {
        UUID jobId = UUID.randomUUID();
        JobNotFoundException exception = new JobNotFoundException(jobId);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleJobNotFoundException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(404);
        assertThat(response.getBody().get("error")).isEqualTo("Not Found");
        assertThat(response.getBody().get("message")).asString().contains(jobId.toString());
        assertThat(response.getBody()).containsKey("timestamp");
    }

    @Test
    void handleInvalidRequestException_returns400() {
        InvalidRequestException exception = new InvalidRequestException("Invalid input");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleInvalidRequestException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(400);
        assertThat(response.getBody().get("error")).isEqualTo("Bad Request");
        assertThat(response.getBody().get("message")).isEqualTo("Invalid input");
        assertThat(response.getBody()).containsKey("timestamp");
    }

    @Test
    void handleFileProcessingException_returns500() {
        FileProcessingException exception = new FileProcessingException("Failed to process file");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleFileProcessingException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("Failed to process file");
        assertThat(response.getBody()).containsKey("timestamp");
    }

    @Test
    void handleGenericException_returns500() {
        Exception exception = new RuntimeException("Unexpected error");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleGenericException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(500);
        assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
        assertThat(response.getBody().get("message")).isEqualTo("An unexpected error occurred");
    }

    @Test
    void handleFileProcessingException_withCause() {
        Exception cause = new RuntimeException("Root cause");
        FileProcessingException exception = new FileProcessingException("Failed", cause);

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleFileProcessingException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("message")).isEqualTo("Failed");
    }
}
