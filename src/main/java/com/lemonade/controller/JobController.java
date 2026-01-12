package com.lemonade.controller;

import com.lemonade.model.dto.JobStatusResponse;
import com.lemonade.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for job status tracking.
 * 
 * <p>Provides endpoint to check the status of asynchronous file processing jobs.
 * Used in conjunction with the POST /api/words/process endpoint when processing files.
 * 
 * <p>Job lifecycle:
 * <ol>
 *   <li>PENDING: Job created, waiting to start</li>
 *   <li>PROCESSING: Currently processing file</li>
 *   <li>COMPLETED: Successfully finished</li>
 *   <li>FAILED: Processing failed (error message available)</li>
 * </ol>
 */
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Job Management", description = "APIs for tracking asynchronous job status")
public class JobController {

    private final JobService jobService;

    /**
     * Retrieves the status and details of a processing job.
     * 
     * <p>Response includes:
     * <ul>
     *   <li>Current status (PENDING, PROCESSING, COMPLETED, FAILED)</li>
     *   <li>Processing statistics (total words, unique words)</li>
     *   <li>Error message if job failed</li>
     *   <li>Timestamps (created at, last updated)</li>
     * </ul>
     * 
     * <p>Example usage:
     * <pre>
     * 1. POST /api/words/process with fileUrl -> returns jobId
     * 2. GET /api/jobs/{jobId} -> check if COMPLETED
     * 3. GET /api/words/{word}/frequency -> query word counts
     * </pre>
     */
    @GetMapping("/{jobId}")
    @Operation(
        summary = "Get job status",
        description = "Retrieve the status and progress of an asynchronous file processing job"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Job status retrieved successfully",
            content = @Content(schema = @Schema(implementation = JobStatusResponse.class))
        ),
        @ApiResponse(responseCode = "404", description = "Job not found")
    })
    public ResponseEntity<JobStatusResponse> getJobStatus(
            @Parameter(description = "The job ID") @PathVariable UUID jobId) {
        
        JobStatusResponse response = jobService.getJobStatus(jobId);
        return ResponseEntity.ok(response);
    }
}
