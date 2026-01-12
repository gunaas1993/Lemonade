package com.lemonade.service;

import com.lemonade.exception.JobNotFoundException;
import com.lemonade.model.InputType;
import com.lemonade.model.Job;
import com.lemonade.model.JobStatus;
import com.lemonade.model.dto.JobStatusResponse;
import com.lemonade.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private JobService jobService;

    private UUID testJobId;
    private Job testJob;

    @BeforeEach
    void setUp() {
        testJobId = UUID.randomUUID();
        testJob = Job.builder()
                .id(testJobId)
                .status(JobStatus.PENDING)
                .inputType(InputType.FILE_URL)
                .inputValue("https://example.com/file.txt")
                .totalWordsProcessed(0L)
                .uniqueWordsProcessed(0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createJob_savesJobWithCorrectAttributes() {
        when(jobRepository.save(any(Job.class))).thenReturn(testJob);

        Job createdJob = jobService.createJob(InputType.FILE_URL, "https://example.com/file.txt");

        assertThat(createdJob).isNotNull();
        assertThat(createdJob.getStatus()).isEqualTo(JobStatus.PENDING);
        assertThat(createdJob.getInputType()).isEqualTo(InputType.FILE_URL);
        assertThat(createdJob.getInputValue()).isEqualTo("https://example.com/file.txt");
        
        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        
        Job savedJob = jobCaptor.getValue();
        assertThat(savedJob.getStatus()).isEqualTo(JobStatus.PENDING);
        assertThat(savedJob.getTotalWordsProcessed()).isEqualTo(0L);
        assertThat(savedJob.getUniqueWordsProcessed()).isEqualTo(0);
    }

    @Test
    void updateJobStatus_updatesStatusSuccessfully() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.of(testJob));
        when(jobRepository.save(any(Job.class))).thenReturn(testJob);

        jobService.updateJobStatus(testJobId, JobStatus.PROCESSING);

        verify(jobRepository).findById(testJobId);
        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        
        assertThat(jobCaptor.getValue().getStatus()).isEqualTo(JobStatus.PROCESSING);
    }

    @Test
    void updateJobStatus_throwsExceptionWhenJobNotFound() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.updateJobStatus(testJobId, JobStatus.PROCESSING))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessageContaining(testJobId.toString());
    }

    @Test
    void updateJobProgress_updatesProgressSuccessfully() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.of(testJob));
        when(jobRepository.save(any(Job.class))).thenReturn(testJob);

        jobService.updateJobProgress(testJobId, 100L, 50);

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        
        Job savedJob = jobCaptor.getValue();
        assertThat(savedJob.getTotalWordsProcessed()).isEqualTo(100L);
        assertThat(savedJob.getUniqueWordsProcessed()).isEqualTo(50);
    }

    @Test
    void markJobCompleted_updatesStatusAndStatistics() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.of(testJob));
        when(jobRepository.save(any(Job.class))).thenReturn(testJob);

        jobService.markJobCompleted(testJobId, 1000L, 500);

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        
        Job savedJob = jobCaptor.getValue();
        assertThat(savedJob.getStatus()).isEqualTo(JobStatus.COMPLETED);
        assertThat(savedJob.getTotalWordsProcessed()).isEqualTo(1000L);
        assertThat(savedJob.getUniqueWordsProcessed()).isEqualTo(500);
    }

    @Test
    void markJobFailed_updatesStatusAndErrorMessage() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.of(testJob));
        when(jobRepository.save(any(Job.class))).thenReturn(testJob);

        String errorMessage = "Failed to download file";
        jobService.markJobFailed(testJobId, errorMessage);

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        
        Job savedJob = jobCaptor.getValue();
        assertThat(savedJob.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(savedJob.getErrorMessage()).isEqualTo(errorMessage);
    }

    @Test
    void getJobStatus_returnsCorrectResponse() {
        testJob.setStatus(JobStatus.COMPLETED);
        testJob.setTotalWordsProcessed(1000L);
        testJob.setUniqueWordsProcessed(500);
        
        when(jobRepository.findById(testJobId)).thenReturn(Optional.of(testJob));

        JobStatusResponse response = jobService.getJobStatus(testJobId);

        assertThat(response.getJobId()).isEqualTo(testJobId);
        assertThat(response.getStatus()).isEqualTo(JobStatus.COMPLETED);
        assertThat(response.getInputType()).isEqualTo(InputType.FILE_URL);
        assertThat(response.getTotalWordsProcessed()).isEqualTo(1000L);
        assertThat(response.getUniqueWordsProcessed()).isEqualTo(500);
    }

    @Test
    void getJobStatus_throwsExceptionWhenJobNotFound() {
        when(jobRepository.findById(testJobId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.getJobStatus(testJobId))
                .isInstanceOf(JobNotFoundException.class)
                .hasMessageContaining(testJobId.toString());
    }
}
