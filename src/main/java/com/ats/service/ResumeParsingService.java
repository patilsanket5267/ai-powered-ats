package com.ats.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ResumeParsingService {

    private final AIService aiService;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Extracts raw text from an uploaded PDF resume.
     */
    public String extractText(MultipartFile file) {
        try (InputStream is = file.getInputStream(); PDDocument document = PDDocument.load(is)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Sends resume text to Gemini and parses the structured JSON it returns.
     */
    public ParsedResume parseResume(String resumeText) {
        String prompt = """
                You are a resume parser. Extract structured data from the resume text below.
                Return ONLY valid JSON (no markdown, no explanation, no code fences) with this exact shape:
                {
                  "skills": ["skill1", "skill2"],
                  "experienceSummary": "2-3 sentence summary of work experience",
                  "educationSummary": "1-2 sentence summary of education",
                  "aiSummary": "2-3 sentence elevator-pitch summary of this candidate, written for a recruiter skimming profiles",
                  "totalExperienceYears": 0.0
                }

                If a field cannot be determined, use an empty array, empty string, or 0.0 as appropriate.

                Resume text:
                %s
                """.formatted(resumeText);

        String raw = aiService.generate(prompt);
        String json = aiService.cleanJson(raw);

        try {
            JsonNode node = mapper.readTree(json);

            ParsedResume result = new ParsedResume();
            result.rawJson = json;

            List<String> skills = new ArrayList<>();
            if (node.has("skills") && node.get("skills").isArray()) {
                node.get("skills").forEach(s -> skills.add(s.asText()));
            }
            result.skills = skills;

            result.experienceSummary = node.path("experienceSummary").asText("");
            result.educationSummary = node.path("educationSummary").asText("");
            result.aiSummary = node.path("aiSummary").asText("");
            result.totalExperienceYears = node.path("totalExperienceYears").asDouble(0.0);

            return result;

        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI response as JSON: " + json, e);
        }
    }

    public static class ParsedResume {
        public List<String> skills;
        public String experienceSummary;
        public String educationSummary;
        public String aiSummary;
        public Double totalExperienceYears;
        public String rawJson;
    }
}
