package com.lemonade.service;

import com.lemonade.exception.JobNotFoundException;
import com.lemonade.model.InputType;
import com.lemonade.model.Job;
import com.lemonade.model.JobStatus;
import com.lemonade.model.dto.JobStatusResponse;
import com.lemonade.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service for managing async processing jobs.
 * 
 * <p>Provides operations for:
 * <ul>
 *   <li>Creating new jobs</li>
 *   <li>Updating job status and progress</li>
 *   <li>Marking jobs as completed or failed</li>
 *   <li>Retrieving job status for monitoring</li>
 * </ul>
 * 
 * <p>Job lifecycle:
 * <pre>
 * PENDING -> PROCESSING -> COMPLETED
 *                       -> FAILED
 * </pre>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final JobRepository jobRepository;

    /**
     * Creates a new job with PENDING status.
     * 
     * <p>Initial state:
     * <ul>
     *   <li>Status: PENDING</li>
     *   <li>Total words processed: 0</li>
     *   <li>Unique words processed: 0</li>
     * </ul>
     * 
     * @param inputType type of input (FILE_URL or STRING)
     * @param inputValue the actual input value (URL or text content)
     * @return the created Job entity with generated ID
     */
    @Transactional
    public Job createJob(InputType inputType, String inputValue) {
        Job job = Job.builder()
                .status(JobStatus.PENDING)
                .inputType(inputType)
                .inputValue(inputValue)
                .totalWordsProcessed(0L)
                .uniqueWordsProcessed(0)
                .build();
        
        Job savedJob = jobRepository.save(job);
        log.info("Created job with id: {}", savedJob.getId());
        return savedJob;
    }

    /**
     * Updates the status of an existing job.
     * 
     * @param jobId the unique job identifier
     * @param status the new status to set
     * @throws JobNotFoundException if job doesn't exist
     */
    @Transactional
    public void updateJobStatus(UUID jobId, JobStatus status) {
        Job job = getJobOrThrow(jobId);
        job.setStatus(status);
        jobRepository.save(job);
        log.info("Updated job {} status to {}", jobId, status);
    }

    /**
     * Updates the processing progress for a job.
     * 
     * <p>Used for incremental progress updates during long-running operations.
     * 
     * @param jobId the unique job identifier
     * @param totalWords total number of words processed so far
     * @param uniqueWords number of unique words found so far
     * @throws JobNotFoundException if job doesn't exist
     */
    @Transactional
    public void updateJobProgress(UUID jobId, Long totalWords, Integer uniqueWords) {
        Job job = getJobOrThrow(jobId);
        job.setTotalWordsProcessed(totalWords);
        job.setUniqueWordsProcessed(uniqueWords);
        jobRepository.save(job);
    }

    /**
     * Marks a job as successfully completed.
     * 
     * <p>Updates both the status and final statistics in a single transaction.
     * 
     * @param jobId the unique job identifier
     * @param totalWords final count of total words processed
     * @param uniqueWords final count of unique words found
     * @throws JobNotFoundException if job doesn't exist
     */
    @Transactional
    public void markJobCompleted(UUID jobId, Long totalWords, Integer uniqueWords) {
        Job job = getJobOrThrow(jobId);
        job.setStatus(JobStatus.COMPLETED);
        job.setTotalWordsProcessed(totalWords);
        job.setUniqueWordsProcessed(uniqueWords);
        jobRepository.save(job);
        log.info("Job {} completed. Total words: {}, Unique words: {}", jobId, totalWords, uniqueWords);
    }

    /**
     * Marks a job as failed with an error message.
     * 
     * <p>Logs the failure at ERROR level for monitoring and alerting.
     * 
     * @param jobId the unique job identifier
     * @param errorMessage description of what went wrong
     * @throws JobNotFoundException if job doesn't exist
     */
    @Transactional
    public void markJobFailed(UUID jobId, String errorMessage) {
        Job job = getJobOrThrow(jobId);
        job.setStatus(JobStatus.FAILED);
        job.setErrorMessage(errorMessage);
        jobRepository.save(job);
        log.error("Job {} failed: {}", jobId, errorMessage);
    }

    /**
     * Retrieves the current status and details of a job.
     * 
     * <p>Returns comprehensive information including:
     * <ul>
     *   <li>Current status (PENDING, PROCESSING, COMPLETED, FAILED)</li>
     *   <li>Processing statistics (total words, unique words)</li>
     *   <li>Error message (if failed)</li>
     *   <li>Timestamps (created, last updated)</li>
     * </ul>
     * 
     * @param jobId the unique job identifier
     * @return response DTO with job details
     * @throws JobNotFoundException if job doesn't exist
     */
    @Transactional(readOnly = true)
    public JobStatusResponse getJobStatus(UUID jobId) {
        Job job = getJobOrThrow(jobId);
        
        return JobStatusResponse.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .inputType(job.getInputType())
                .totalWordsProcessed(job.getTotalWordsProcessed())
                .uniqueWordsProcessed(job.getUniqueWordsProcessed())
                .errorMessage(job.getErrorMessage())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }

    /**
     * Retrieves a job by ID or throws an exception if not found.
     * 
     * <p>This helper method centralizes the common pattern of:
     * <ol>
     *   <li>Find job by ID</li>
     *   <li>Throw JobNotFoundException if not found</li>
     * </ol>
     * 
     * <p>Eliminates code duplication across all job update methods.
     * 
     * @param jobId the unique job identifier
     * @return the Job entity
     * @throws JobNotFoundException if job with given ID doesn't exist
     */
    private Job getJobOrThrow(UUID jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));
    }
}
