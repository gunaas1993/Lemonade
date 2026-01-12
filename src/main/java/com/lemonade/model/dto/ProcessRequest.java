package com.lemonade.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessRequest {

    private String text;

    private String fileUrl;

    public boolean hasText() {
        return text != null && !text.trim().isEmpty();
    }

    public boolean hasFileUrl() {
        return fileUrl != null && !fileUrl.trim().isEmpty();
    }
}
