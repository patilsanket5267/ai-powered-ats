package com.ats.repository;

import com.ats.entity.Job;
import com.ats.entity.JobStatus;
import com.ats.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {
    List<Job> findByStatus(JobStatus status);
    List<Job> findByRecruiter(User recruiter);
}
