package com.ats.service;

import com.ats.entity.Candidate;
import com.ats.entity.Job;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchingService {

    private final AIService aiService;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Scores how well a candidate matches a job using AI.
     * Never throws — if the AI call or JSON parsing fails, returns a fallback
     * MatchResult with score=null so the application still saves and the
     * recruiter/candidate can see what happened instead of losing the application.
     */
    public MatchResult scoreMatch(Candidate candidate, Job job) {
        String candidateProfile = """
                Skills: %s
                Experience summary: %s
                Education: %s
                Total years of experience: %s
                """.formatted(
                String.join(", ", candidate.getSkills() == null ? List.of() : candidate.getSkills()),
                nullSafe(candidate.getExperienceSummary()),
                nullSafe(candidate.getEducationSummary()),
                candidate.getTotalExperienceYears() == null ? "unknown" : candidate.getTotalExperienceYears().toString()
        );

        String prompt = """
                You are an ATS matching engine. Compare the candidate profile to the job below
                and score how well they match.

                Return ONLY valid JSON (no markdown, no code fences) with this exact shape:
                {
                  "score": 0,
                  "matchedSkills": ["skill1"],
                  "missingSkills": ["skill2"],
                  "candidateSummary": "2-3 sentence elevator-pitch summary of this candidate for a recruiter",
                  "summary": "2-3 sentence explanation of the score, mentioning strengths and gaps"
                }

                score must be an integer from 0 to 100.

                Job title: %s
                Job description: %s
                Job requirements: %s

                Candidate profile:
                %s
                """.formatted(
                job.getTitle(),
                nullSafe(job.getDescription()),
                nullSafe(job.getRequirements()),
                candidateProfile
        );

        try {
            String raw = aiService.generate(prompt);
            String json = aiService.cleanJson(raw);

            JsonNode node = mapper.readTree(json);

            MatchResult result = new MatchResult();
            result.score = node.path("score").asInt(0);
            result.summary = node.path("summary").asText("");
            result.candidateSummary = node.path("candidateSummary").asText("");
            result.matchedSkills = extractStringList(node, "matchedSkills");
            result.missingSkills = extractStringList(node, "missingSkills");
            return result;

        } catch (Exception e) {
            // Don't let an AI hiccup (rate limit, malformed JSON, network blip) block
            // the application from being saved. Log it and return a clear fallback.
            log.error("AI match scoring failed for candidate {} / job {}: {}",
                    candidate.getId(), job.getId(), e.getMessage(), e);

            MatchResult fallback = new MatchResult();
            fallback.score = null;
            fallback.summary = "AI scoring is temporarily unavailable for this application. "
                    + "You can retry later — the application itself was still recorded.";
            fallback.candidateSummary = "";
            fallback.matchedSkills = new ArrayList<>();
            fallback.missingSkills = new ArrayList<>();
            return fallback;
        }
    }

    private List<String> extractStringList(JsonNode node, String field) {
        List<String> list = new ArrayList<>();
        JsonNode arr = node.path(field);
        if (arr.isArray()) {
            arr.forEach(n -> list.add(n.asText()));
        }
        return list;
    }

    private String nullSafe(String s) {
        return s == null || s.isBlank() ? "not specified" : s;
    }

    public static class MatchResult {
        public Integer score;
        public String summary;
        public String candidateSummary;
        public List<String> matchedSkills;
        public List<String> missingSkills;
    }
}
