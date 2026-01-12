package com.lemonade.model.dto;

import com.lemonade.model.InputType;
import com.lemonade.model.JobStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobStatusResponse {

    private UUID jobId;
    private JobStatus status;
    private InputType inputType;
    private Long totalWordsProcessed;
    private Integer uniqueWordsProcessed;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
