package com.ats.controller;

import com.ats.entity.Candidate;
import com.ats.entity.User;
import com.ats.security.CurrentUserProvider;
import com.ats.service.CandidateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateService candidateService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/me")
    public ResponseEntity<Candidate> getMyProfile() {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(candidateService.getProfile(user));
    }

    /**
     * Edit basic profile fields: full name and phone. Send only what changed;
     * omitted/blank fullName is left as-is, phone can be set to "" to clear it.
     */
    @PutMapping("/me")
    public ResponseEntity<Candidate> updateMyProfile(@RequestBody java.util.Map<String, String> body) {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(candidateService.updateProfile(user, body.get("fullName"), body.get("phone")));
    }

    /**
     * Upload a PDF resume. Text is extracted and sent to Gemini for structuring
     * (skills, experience summary, education summary, years of experience).
     */
    @PostMapping(value = "/me/resume", consumes = "multipart/form-data")
    public ResponseEntity<Candidate> uploadResume(@RequestParam("file") MultipartFile file) {
        User user = currentUserProvider.getCurrentUser();
        return ResponseEntity.ok(candidateService.uploadAndParseResume(user, file));
    }

    /**
     * View or download a candidate's resume PDF by candidate ID.
     * The candidate themselves, or a recruiter who received an application from
     * them, can access this. Use ?download=true for a forced download (Content-Disposition:
     * attachment); omit it to let the browser display the PDF inline (e.g. in a new tab).
     */
    @GetMapping("/{candidateId}/resume")
    public ResponseEntity<byte[]> getResume(@PathVariable Long candidateId,
                                             @RequestParam(value = "download", defaultValue = "false") boolean download) {
        User requester = currentUserProvider.getCurrentUser();
        Candidate candidate = candidateService.getResumeForDownload(candidateId, requester);

        String filename = candidate.getResumeFileName() != null ? candidate.getResumeFileName() : "resume.pdf";
        String contentType = candidate.getResumeContentType() != null ? candidate.getResumeContentType() : "application/pdf";
        String disposition = (download ? "attachment" : "inline") + "; filename=\"" + filename.replace("\"", "") + "\"";

        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, contentType)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(candidate.getResumeFileBytes());
    }
}
