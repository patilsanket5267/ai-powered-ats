package com.ats.repository;

import com.ats.entity.Candidate;
import com.ats.entity.Job;
import com.ats.entity.SavedJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    List<SavedJob> findByCandidateOrderBySavedAtDesc(Candidate candidate);
    Optional<SavedJob> findByCandidateAndJob(Candidate candidate, Job job);
    boolean existsByCandidateAndJob(Candidate candidate, Job job);
}
