package com.ats.repository;

import com.ats.entity.Candidate;
import com.ats.entity.Job;
import com.ats.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByJobOrderByMatchScoreDesc(Job job);

    List<JobApplication> findByCandidate(Candidate candidate);

    Optional<JobApplication> findByCandidateAndJob(Candidate candidate, Job job);

    boolean existsByCandidateAndJob(Candidate candidate, Job job);
}
