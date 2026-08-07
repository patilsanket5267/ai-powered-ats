package com.ats.controller;

import com.ats.entity.SavedJob;
import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.SavedJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saved-jobs")
@RequiredArgsConstructor
public class SavedJobController {

    private final SavedJobService savedJobService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping("/{jobId}")
    public ResponseEntity<SavedJob> saveJob(@PathVariable Long jobId) {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(savedJobService.saveJob(user, jobId));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> unsaveJob(@PathVariable Long jobId) {
        User user = currentUserProvider.getCurrentUser();
        savedJobService.unsaveJob(user, jobId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mine")
    public ResponseEntity<List<SavedJob>> getMySavedJobs() {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(savedJobService.getSavedJobs(user));
    }
}
