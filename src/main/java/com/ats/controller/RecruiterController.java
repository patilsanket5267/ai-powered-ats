package com.ats.controller;

import com.ats.entity.RecruiterProfile;
import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.RecruiterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recruiters")
@RequiredArgsConstructor
public class RecruiterController {

    private final RecruiterService recruiterService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/me")
    public ResponseEntity<RecruiterProfile> getMyProfile() {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(recruiterService.getProfile(user));
    }

    @PutMapping("/me")
    public ResponseEntity<RecruiterProfile> updateMyProfile(@RequestBody java.util.Map<String, String> body) {
        User user = currentUserProvider.getCurrentUser();
        RecruiterProfile updates = RecruiterProfile.builder()
                .companyName(body.get("companyName"))
                .companyWebsite(body.get("companyWebsite"))
                .phone(body.get("phone"))
                .bio(body.get("bio"))
                .build();
        return ResponseEntity.ok(recruiterService.updateProfile(user, body.get("fullName"), updates));
    }
}
