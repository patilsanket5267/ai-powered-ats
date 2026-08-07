package com.ats.service;

import com.ats.entity.*;
import com.ats.repository.CandidateRepository;
import com.ats.repository.JobApplicationRepository;
import com.ats.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final MatchingService matchingService;
    private final NotificationService notificationService;

    /**
     * Candidate applies to a job. Immediately runs the AI match score so
     * recruiters can rank applicants right away.
     */
    public JobApplication apply(User user, Long jobId) {
        Candidate candidate = candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        if (applicationRepository.existsByCandidateAndJob(candidate, job)) {
            throw new IllegalStateException("You have already applied to this job");
        }

        if (candidate.getSkills() == null || candidate.getSkills().isEmpty()) {
            throw new IllegalStateException("Please upload and parse your resume before applying");
        }

        MatchingService.MatchResult match = matchingService.scoreMatch(candidate, job);

        JobApplication application = JobApplication.builder()
                .candidate(candidate)
                .job(job)
                .status(ApplicationStatus.APPLIED)
                .matchScore(match.score)
                .matchSummary(match.summary)
                .candidateSummary(match.candidateSummary)
                .matchedSkills(match.matchedSkills)
                .missingSkills(match.missingSkills)
                .build();

        JobApplication saved = applicationRepository.save(application);
        notificationService.notifyApplicationReceived(saved);

        return saved;
    }

    /**
     * Recruiter view: applicants for a job, ranked by AI match score (best first),
     * with optional search/filtering and pagination.
     *
     * @param search    matches candidate name, case-insensitive substring (nullable)
     * @param minScore  only include applications with matchScore >= this value (nullable)
     * @param skill     only include applicants whose matchedSkills contains this skill,
     *                  case-insensitive (nullable)
     * @param status    only include applications in this status (nullable)
     * @param page      0-based page index
     * @param size      page size
     */
    public com.ats.dto.PageResponse<JobApplication> getApplicantsForJob(
            Long jobId, User recruiter, String search, Integer minScore, String skill,
            ApplicationStatus status, int page, int size) {

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        if (!job.getRecruiter().getId().equals(recruiter.getId())) {
            throw new SecurityException("You do not own this job posting");
        }

        List<JobApplication> all = applicationRepository.findByJobOrderByMatchScoreDesc(job);

        List<JobApplication> filtered = all.stream()
                .filter(a -> search == null || search.isBlank()
                        || a.getCandidate().getUser().getFullName().toLowerCase().contains(search.toLowerCase()))
                .filter(a -> minScore == null || (a.getMatchScore() != null && a.getMatchScore() >= minScore))
                .filter(a -> skill == null || skill.isBlank()
                        || (a.getMatchedSkills() != null && a.getMatchedSkills().stream()
                                .anyMatch(s -> s.equalsIgnoreCase(skill))))
                .filter(a -> status == null || a.getStatus() == status)
                .collect(java.util.stream.Collectors.toList());

        return com.ats.dto.PageResponse.of(filtered, page, size);
    }

    /**
     * Recruiter view: all applicants for a job, ranked by AI match score (best first).
     * Kept for internal callers (e.g. analytics) that need the full unfiltered list.
     */
    public List<JobApplication> getApplicantsForJob(Long jobId, User recruiter) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        if (!job.getRecruiter().getId().equals(recruiter.getId())) {
            throw new SecurityException("You do not own this job posting");
        }

        return applicationRepository.findByJobOrderByMatchScoreDesc(job);
    }

    /**
     * Candidate view: all of their own applications.
     */
    public List<JobApplication> getApplicationsForCandidate(User user) {
        Candidate candidate = candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));
        return applicationRepository.findByCandidate(candidate);
    }

    public JobApplication updateStatus(Long applicationId, User recruiter, ApplicationStatus newStatus) {
        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        if (!application.getJob().getRecruiter().getId().equals(recruiter.getId())) {
            throw new SecurityException("You do not own this job posting");
        }

        application.setStatus(newStatus);
        JobApplication saved = applicationRepository.save(application);

        notificationService.notifyStatusChange(saved, newStatus);

        return saved;
    }

    /**
     * Re-runs AI scoring on an existing application. Useful when the original
     * scoring failed (AI outage, rate limit) and matchScore came back null.
     */
    public JobApplication retryScoring(Long applicationId, User user) {
        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        boolean isOwner = application.getCandidate().getUser().getId().equals(user.getId());
        boolean isRecruiterForJob = application.getJob().getRecruiter().getId().equals(user.getId());
        if (!isOwner && !isRecruiterForJob) {
            throw new SecurityException("You do not have access to this application");
        }

        MatchingService.MatchResult match = matchingService.scoreMatch(application.getCandidate(), application.getJob());
        application.setMatchScore(match.score);
        application.setMatchSummary(match.summary);
        application.setCandidateSummary(match.candidateSummary);
        application.setMatchedSkills(match.matchedSkills);
        application.setMissingSkills(match.missingSkills);

        return applicationRepository.save(application);
    }
}
