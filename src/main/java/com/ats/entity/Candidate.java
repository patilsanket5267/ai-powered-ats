package com.ats.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "candidates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String phone;

    @Column(length = 500)
    private String resumeFileName;

    private String resumeContentType;

    // The actual PDF bytes, so recruiters can view/download the original file.
    // No @Lob here on purpose — Hibernate maps byte[] to PostgreSQL's bytea by
    // default, which is what we want (see the earlier @Lob/oid issue with String fields).
    @com.fasterxml.jackson.annotation.JsonIgnore
    private byte[] resumeFileBytes;

    @Column(columnDefinition = "TEXT")
    private String resumeRawText;

    // Structured fields extracted by AI from the resume
    @ElementCollection
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "candidate_id"))
    @Column(name = "skill")
    @Builder.Default
    private List<String> skills = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String experienceSummary; // AI-generated summary of work experience

    @Column(columnDefinition = "TEXT")
    private String educationSummary;

    @Column(columnDefinition = "TEXT")
    private String aiSummary; // AI elevator-pitch summary of the candidate overall (not job-specific)

    private Double totalExperienceYears;

    @Column(columnDefinition = "TEXT")
    private String parsedJson; // raw structured JSON returned by the AI, kept for reference
}
