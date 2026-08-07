package com.ats.controller;

import com.ats.entity.ApplicationStatus;
import com.ats.entity.JobApplication;
import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;
    private final CurrentUserProvider currentUserProvider;

    // Candidate applies to a job; triggers AI match scoring immediately
    @PostMapping("/apply/{jobId}")
    public ResponseEntity<JobApplication> apply(@PathVariable Long jobId) {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(applicationService.apply(user, jobId));
    }

    // Candidate: view all of my applications
    @GetMapping("/mine")
    public ResponseEntity<List<JobApplication>> getMyApplications() {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(applicationService.getApplicationsForCandidate(user));
    }

    // Recruiter: view applicants for a job, ranked by AI match score.
    // Optional filters: search (candidate name), minScore, skill, status. Paginated.
    @GetMapping("/job/{jobId}")
    public ResponseEntity<com.ats.dto.PageResponse<JobApplication>> getApplicantsForJob(
            @PathVariable Long jobId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        User recruiter = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(applicationService.getApplicantsForJob(
                jobId, recruiter, search, minScore, skill, status, page, size));
    }

    // Retry AI scoring if it failed the first time (candidate or the job's recruiter can trigger)
    @PostMapping("/{applicationId}/retry-score")
    public ResponseEntity<JobApplication> retryScoring(@PathVariable Long applicationId) {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(applicationService.retryScoring(applicationId, user));
    }

    // Recruiter: move an applicant through the pipeline (SCREENING, INTERVIEW, OFFER, REJECTED, HIRED)
    @PutMapping("/{applicationId}/status")
    public ResponseEntity<JobApplication> updateStatus(@PathVariable Long applicationId,
                                                         @RequestBody Map<String, String> body) {
        User recruiter = currentUserProvider.getCurrentUser();
        ApplicationStatus newStatus = ApplicationStatus.valueOf(body.get("status").toUpperCase());
        return ResponseEntity.ok(applicationService.updateStatus(applicationId, recruiter, newStatus));
    }
}
