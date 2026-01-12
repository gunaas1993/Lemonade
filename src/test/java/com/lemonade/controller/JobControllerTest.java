package com.lemonade.controller;

import com.lemonade.exception.JobNotFoundException;
import com.lemonade.model.InputType;
import com.lemonade.model.JobStatus;
import com.lemonade.model.dto.JobStatusResponse;
import com.lemonade.service.JobService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobControllerTest {

    @Mock
    private JobService jobService;

    @InjectMocks
    private JobController jobController;

    @Test
    void getJobStatus_withValidJobId_returnsJobStatus() {
        UUID jobId = UUID.randomUUID();
        JobStatusResponse serviceResponse = JobStatusResponse.builder()
                .jobId(jobId)
                .status(JobStatus.COMPLETED)
                .inputType(InputType.FILE_URL)
                .totalWordsProcessed(1000L)
                .uniqueWordsProcessed(500)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(jobService.getJobStatus(jobId)).thenReturn(serviceResponse);

        ResponseEntity<JobStatusResponse> response = jobController.getJobStatus(jobId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getJobId()).isEqualTo(jobId);
        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.COMPLETED);
        assertThat(response.getBody().getTotalWordsProcessed()).isEqualTo(1000L);
        verify(jobService).getJobStatus(jobId);
    }

    @Test
    void getJobStatus_withPendingJob_returnsPendingStatus() {
        UUID jobId = UUID.randomUUID();
        JobStatusResponse serviceResponse = JobStatusResponse.builder()
                .jobId(jobId)
                .status(JobStatus.PENDING)
                .inputType(InputType.FILE_URL)
                .totalWordsProcessed(0L)
                .uniqueWordsProcessed(0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(jobService.getJobStatus(jobId)).thenReturn(serviceResponse);

        ResponseEntity<JobStatusResponse> response = jobController.getJobStatus(jobId);

        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.PENDING);
        assertThat(response.getBody().getTotalWordsProcessed()).isEqualTo(0L);
    }

    @Test
    void getJobStatus_withFailedJob_includesErrorMessage() {
        UUID jobId = UUID.randomUUID();
        JobStatusResponse serviceResponse = JobStatusResponse.builder()
                .jobId(jobId)
                .status(JobStatus.FAILED)
                .inputType(InputType.FILE_URL)
                .errorMessage("Failed to download file")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(jobService.getJobStatus(jobId)).thenReturn(serviceResponse);

        ResponseEntity<JobStatusResponse> response = jobController.getJobStatus(jobId);

        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(response.getBody().getErrorMessage()).isEqualTo("Failed to download file");
    }

    @Test
    void getJobStatus_withInvalidJobId_throwsNotFoundException() {
        UUID jobId = UUID.randomUUID();

        when(jobService.getJobStatus(jobId))
                .thenThrow(new JobNotFoundException(jobId));

        assertThatThrownBy(() -> jobController.getJobStatus(jobId))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessageContaining(jobId.toString());
    }
}
