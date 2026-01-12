package com.lemonade.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a word and its global frequency count.
 * 
 * <p>This table stores the accumulated count of each unique word across
 * all processed text and files. The frequency is incremented each time
 * the word appears in any processing job.
 * 
 * <p>Key characteristics:
 * <ul>
 *   <li>Words are stored in normalized form (lowercase, no punctuation)</li>
 *   <li>Unique constraint on word column prevents duplicates</li>
 *   <li>Indexed for fast lookups (O(1) average time complexity)</li>
 *   <li>Frequency accumulates globally across all jobs</li>
 * </ul>
 */
@Entity
@Table(name = "words", indexes = {
    @Index(name = "idx_word", columnList = "word", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Word {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String word;

    @Column(nullable = false)
    @Builder.Default
    private Long frequency = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
