package com.ats.service;

import com.ats.entity.Candidate;
import com.ats.entity.User;
import com.ats.repository.CandidateRepository;
import com.ats.repository.JobApplicationRepository;
import com.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final JobApplicationRepository applicationRepository;
    private final ResumeParsingService resumeParsingService;
    private final UserRepository userRepository;

    public Candidate getProfile(User user) {
        return candidateRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found"));
    }

    /**
     * Updates editable candidate profile fields: full name (on the User record) and phone
     * (on the Candidate record). Both are optional — pass null/blank to leave unchanged.
     */
    public Candidate updateProfile(User user, String fullName, String phone) {
        if (fullName != null && !fullName.isBlank()) {
            user.setFullName(fullName);
            userRepository.save(user);
        }

        Candidate candidate = getProfile(user);
        if (phone != null) {
            candidate.setPhone(phone);
        }
        return candidateRepository.save(candidate);
    }

    /**
     * Uploads a resume PDF, extracts its text, sends it to the AI for structuring,
     * and saves the parsed fields onto the candidate's profile. The original PDF
     * bytes are also stored so recruiters can view/download it later.
     */
    public Candidate uploadAndParseResume(User user, MultipartFile file) {
        Candidate candidate = getProfile(user);

        String rawText = resumeParsingService.extractText(file);
        ResumeParsingService.ParsedResume parsed = resumeParsingService.parseResume(rawText);

        try {
            candidate.setResumeFileBytes(file.getBytes());
        } catch (IOException e) {
            throw new RuntimeException("Failed to read uploaded file: " + e.getMessage(), e);
        }
        candidate.setResumeFileName(file.getOriginalFilename());
        candidate.setResumeContentType(file.getContentType() != null ? file.getContentType() : "application/pdf");
        candidate.setResumeRawText(rawText);
        candidate.setSkills(parsed.skills);
        candidate.setExperienceSummary(parsed.experienceSummary);
        candidate.setEducationSummary(parsed.educationSummary);
        candidate.setAiSummary(parsed.aiSummary);
        candidate.setTotalExperienceYears(parsed.totalExperienceYears);
        candidate.setParsedJson(parsed.rawJson);

        return candidateRepository.save(candidate);
    }

    /**
     * Fetches a candidate's resume file for download/viewing.
     * Access is allowed for: the candidate themselves, or a recruiter who has
     * received at least one application from this candidate (so recruiters can't
     * browse arbitrary candidates' resumes they have no relationship with).
     */
    public Candidate getResumeForDownload(Long candidateId, User requester) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found: " + candidateId));

        boolean isOwner = candidate.getUser().getId().equals(requester.getId());
        boolean isRecruiterWithAccess = applicationRepository.findByCandidate(candidate).stream()
                .anyMatch(app -> app.getJob().getRecruiter().getId().equals(requester.getId()));

        if (!isOwner && !isRecruiterWithAccess) {
            throw new SecurityException("You do not have access to this candidate's resume");
        }

        if (candidate.getResumeFileBytes() == null) {
            throw new IllegalStateException("This candidate has not uploaded a resume yet");
        }

        return candidate;
    }
}
