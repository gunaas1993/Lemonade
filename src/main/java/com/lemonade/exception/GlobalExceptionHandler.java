package com.lemonade.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global exception handler for all REST controllers.
 * 
 * <p>Provides consistent error responses across all endpoints:
 * <ul>
 *   <li>Logs all errors for monitoring and debugging</li>
 *   <li>Returns standardized JSON error format</li>
 *   <li>Maps exceptions to appropriate HTTP status codes</li>
 * </ul>
 * 
 * <p>Error response format:
 * <pre>{@code
 * {
 *   "timestamp": "2026-01-12T10:00:00",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Job not found with id: abc-123"
 * }
 * }</pre>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Handles job not found errors.
     * 
     * <p>Returns 404 Not Found when a job ID doesn't exist in the database.
     * Common scenario: Client tries to check status of invalid/expired job ID.
     */
    @ExceptionHandler(JobNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleJobNotFoundException(JobNotFoundException ex) {
        log.error("Job not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles invalid request errors.
     * 
     * <p>Returns 400 Bad Request for client errors such as:
     * <ul>
     *   <li>Missing required fields (no text or fileUrl provided)</li>
     *   <li>Conflicting fields (both text and fileUrl provided)</li>
     *   <li>Invalid format or values</li>
     * </ul>
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRequestException(InvalidRequestException ex) {
        log.error("Invalid request: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Handles file processing errors.
     * 
     * <p>Returns 500 Internal Server Error for failures during file processing:
     * <ul>
     *   <li>Unable to download file from URL</li>
     *   <li>Network timeouts</li>
     *   <li>Corrupted or invalid file content</li>
     *   <li>Database write failures</li>
     * </ul>
     */
    @ExceptionHandler(FileProcessingException.class)
    public ResponseEntity<Map<String, Object>> handleFileProcessingException(FileProcessingException ex) {
        log.error("File processing error: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    /**
     * Handles all unexpected exceptions.
     * 
     * <p>Catches any exception not handled by specific handlers above.
     * Returns generic error message to avoid leaking implementation details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    /**
     * Builds a standardized error response.
     * 
     * <p>Creates a consistent JSON structure for all error responses
     * including timestamp, status code, error type, and message.
     * 
     * @param status HTTP status to return
     * @param message error message to include in response
     * @return ResponseEntity with error details and status
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> errorResponse = new LinkedHashMap<>();
        errorResponse.put("timestamp", LocalDateTime.now());
        errorResponse.put("status", status.value());
        errorResponse.put("error", status.getReasonPhrase());
        errorResponse.put("message", message);
        return new ResponseEntity<>(errorResponse, status);
    }
}
