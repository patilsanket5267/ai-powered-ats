package com.ats.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "job_applications", uniqueConstraints = @UniqueConstraint(columnNames = {"candidate_id", "job_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    // AI-generated match score (0-100). Null if AI scoring failed/is pending.
    private Integer matchScore;

    @Column(columnDefinition = "TEXT")
    private String matchSummary; // AI reasoning: strengths/gaps

    @Column(columnDefinition = "TEXT")
    private String candidateSummary; // AI elevator-pitch summary of the candidate for this job

    @ElementCollection
    @CollectionTable(name = "application_matched_skills", joinColumns = @JoinColumn(name = "application_id"))
    @Column(name = "skill")
    @Builder.Default
    private java.util.List<String> matchedSkills = new java.util.ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "application_missing_skills", joinColumns = @JoinColumn(name = "application_id"))
    @Column(name = "skill")
    @Builder.Default
    private java.util.List<String> missingSkills = new java.util.ArrayList<>();

    @Builder.Default
    private LocalDateTime appliedAt = LocalDateTime.now();
}
