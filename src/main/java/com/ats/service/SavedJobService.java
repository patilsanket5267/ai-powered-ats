package com.ats.service;

import com.ats.entity.Candidate;
import com.ats.entity.Job;
import com.ats.entity.SavedJob;
import com.ats.entity.User;
import com.ats.repository.CandidateRepository;
import com.ats.repository.JobRepository;
import com.ats.repository.SavedJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SavedJobService {

    private final SavedJobRepository savedJobRepository;
    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;

    public SavedJob saveJob(User user, Long jobId) {
        Candidate candidate = candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        return savedJobRepository.findByCandidateAndJob(candidate, job)
                .orElseGet(() -> savedJobRepository.save(
                        SavedJob.builder().candidate(candidate).job(job).build()));
    }

    public void unsaveJob(User user, Long jobId) {
        Candidate candidate = candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        savedJobRepository.findByCandidateAndJob(candidate, job)
                .ifPresent(savedJobRepository::delete);
    }

    public List<SavedJob> getSavedJobs(User user) {
        Candidate candidate = candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));
        return savedJobRepository.findByCandidateOrderBySavedAtDesc(candidate);
    }
}
