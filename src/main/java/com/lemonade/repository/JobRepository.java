package com.lemonade.repository;

import com.lemonade.model.Job;
import com.lemonade.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID> {

    List<Job> findByStatusOrderByCreatedAtDesc(JobStatus status);
}
