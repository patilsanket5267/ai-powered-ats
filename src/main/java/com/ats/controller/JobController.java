package com.ats.controller;

import com.ats.entity.Job;
import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;
    private final CurrentUserProvider currentUserProvider;

    // Public: browse open jobs, with optional keyword/location search and pagination
    @GetMapping
    public ResponseEntity<com.ats.dto.PageResponse<Job>> getAllOpenJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(jobService.searchOpenJobs(keyword, location, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Job> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getJobById(id));
    }

    // Recruiter only
    @PostMapping
    public ResponseEntity<Job> createJob(@RequestBody Job job) {
        User recruiter = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(jobService.createJob(recruiter, job));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<Job>> getMyJobs() {
        User recruiter = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(jobService.getJobsByRecruiter(recruiter));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Job> updateJob(@PathVariable Long id, @RequestBody Job job) {
        User recruiter = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(jobService.updateJob(id, recruiter, job));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJob(@PathVariable Long id) {
        User recruiter = currentUserProvider.getCurrentUser();
        jobService.deleteJob(id, recruiter);
        return ResponseEntity.noContent().build();
    }
}
