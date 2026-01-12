package com.lemonade.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing an asynchronous file processing job.
 * 
 * <p>Jobs are created when a file URL is submitted for processing.
 * The job tracks the processing lifecycle from PENDING to COMPLETED/FAILED.
 * 
 * <p>Job lifecycle states:
 * <ol>
 *   <li>PENDING: Job created, waiting to start processing</li>
 *   <li>PROCESSING: Currently processing the file</li>
 *   <li>COMPLETED: Successfully processed all words</li>
 *   <li>FAILED: Processing failed (error details in errorMessage)</li>
 * </ol>
 * 
 * <p>Statistics tracked:
 * <ul>
 *   <li>Total words processed: Count of all words including duplicates</li>
 *   <li>Unique words processed: Count of distinct words found</li>
 * </ul>
 */
@Entity
@Table(name = "jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "input_type", nullable = false, length = 20)
    private InputType inputType;

    @Column(name = "input_value", columnDefinition = "TEXT")
    private String inputValue;

    @Column(name = "total_words_processed")
    @Builder.Default
    private Long totalWordsProcessed = 0L;

    @Column(name = "unique_words_processed")
    @Builder.Default
    private Integer uniqueWordsProcessed = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
