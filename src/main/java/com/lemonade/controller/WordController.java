package com.lemonade.controller;

import com.lemonade.exception.InvalidRequestException;
import com.lemonade.model.dto.ProcessRequest;
import com.lemonade.model.dto.ProcessResponse;
import com.lemonade.model.dto.WordFrequencyResponse;
import com.lemonade.service.WordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for word frequency processing and retrieval.
 * 
 * <p>Provides two main endpoints:
 * <ul>
 *   <li>POST /api/words/process - Process text or file URL</li>
 *   <li>GET /api/words/{word}/frequency - Get frequency for a specific word</li>
 * </ul>
 * 
 * <p>Processing modes:
 * <ul>
 *   <li>Synchronous: Provide 'text' field, get immediate results (200 OK)</li>
 *   <li>Asynchronous: Provide 'fileUrl' field, get job ID (202 Accepted)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/words")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Word Processing", description = "APIs for word frequency processing and retrieval")
public class WordController {

    private final WordService wordService;

    /**
     * Processes words from text or file URL.
     * 
     * <p>Input validation:
     * <ul>
     *   <li>Must provide exactly one of: 'text' or 'fileUrl'</li>
     *   <li>Providing both or neither will result in 400 Bad Request</li>
     * </ul>
     * 
     * <p>Response depends on input type:
     * <ul>
     *   <li>Text input: 200 OK with processing statistics</li>
     *   <li>File URL: 202 Accepted with job ID for tracking</li>
     * </ul>
     */
    @PostMapping("/process")
    @Operation(
        summary = "Process text or file URL",
        description = "Process text directly (synchronous) or from a file URL (asynchronous). " +
                      "Provide either 'text' or 'fileUrl', but not both."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Text processed successfully (synchronous)",
            content = @Content(schema = @Schema(implementation = ProcessResponse.class))
        ),
        @ApiResponse(
            responseCode = "202",
            description = "File processing job created (asynchronous)",
            content = @Content(schema = @Schema(implementation = ProcessResponse.class))
        ),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<ProcessResponse> processWords(@RequestBody ProcessRequest request) {
        validateProcessRequest(request);
        
        if (request.hasText()) {
            return handleTextProcessing(request.getText());
        } else {
            return handleFileProcessing(request.getFileUrl());
        }
    }

    /**
     * Gets the frequency count for a specific word.
     * 
     * <p>Returns the global accumulated frequency across all processed text and files.
     * If the word has never been processed, returns frequency of 0.
     * 
     * <p>The word is normalized before lookup (lowercase, no punctuation).
     */
    @GetMapping("/{word}/frequency")
    @Operation(
        summary = "Get word frequency",
        description = "Retrieve the global frequency count for a specific word. " +
                      "Returns 0 if the word has not been processed yet."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Word frequency retrieved successfully",
            content = @Content(schema = @Schema(implementation = WordFrequencyResponse.class))
        )
    })
    public ResponseEntity<WordFrequencyResponse> getWordFrequency(
            @Parameter(description = "The word to query") @PathVariable String word) {
        
        WordFrequencyResponse response = wordService.getWordFrequency(word);
        return ResponseEntity.ok(response);
    }

    /**
     * Validates the process request has exactly one input type.
     * 
     * <p>Valid scenarios:
     * <ul>
     *   <li>text provided, fileUrl not provided</li>
     *   <li>fileUrl provided, text not provided</li>
     * </ul>
     * 
     * <p>Invalid scenarios:
     * <ul>
     *   <li>Neither text nor fileUrl provided</li>
     *   <li>Both text and fileUrl provided</li>
     * </ul>
     * 
     * @param request the request to validate
     * @throws InvalidRequestException if validation fails
     */
    private void validateProcessRequest(ProcessRequest request) {
        boolean hasText = request.hasText();
        boolean hasFileUrl = request.hasFileUrl();
        
        if (!hasText && !hasFileUrl) {
            throw new InvalidRequestException(
                "Must provide either 'text' or 'fileUrl'"
            );
        }
        
        if (hasText && hasFileUrl) {
            throw new InvalidRequestException(
                "Must provide only one of 'text' or 'fileUrl', not both"
            );
        }
    }

    /**
     * Handles synchronous text processing.
     * 
     * <p>Processes the text immediately and returns results.
     * 
     * @param text the text content to process
     * @return 200 OK with processing statistics
     */
    private ResponseEntity<ProcessResponse> handleTextProcessing(String text) {
        ProcessResponse response = wordService.processText(text);
        return ResponseEntity.ok(response);
    }

    /**
     * Handles asynchronous file processing.
     * 
     * <p>Creates a job and returns immediately with job ID.
     * Client can use job ID to track processing progress.
     * 
     * @param fileUrl the URL of the file to process
     * @return 202 Accepted with job ID
     */
    private ResponseEntity<ProcessResponse> handleFileProcessing(String fileUrl) {
        ProcessResponse response = wordService.processFileUrl(fileUrl);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
