package com.lemonade.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessResponse {

    private String message;
    private Long totalWordsProcessed;
    private Integer uniqueWordsProcessed;
    private UUID jobId;
    private String status;
}
