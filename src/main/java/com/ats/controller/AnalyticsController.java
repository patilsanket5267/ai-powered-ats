package com.ats.controller;

import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/recruiter")
    public ResponseEntity<Map<String, Object>> getRecruiterAnalytics() {
        User recruiter = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(analyticsService.getRecruiterAnalytics(recruiter));
    }
}
