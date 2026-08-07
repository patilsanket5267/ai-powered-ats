package com.ats.service;

import com.ats.entity.*;
import com.ats.repository.JobApplicationRepository;
import com.ats.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final JobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;

    public Map<String, Object> getRecruiterAnalytics(User recruiter) {
        List<Job> jobs = jobRepository.findByRecruiter(recruiter);

        List<JobApplication> allApplications = new ArrayList<>();
        for (Job job : jobs) {
            allApplications.addAll(applicationRepository.findByJobOrderByMatchScoreDesc(job));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalJobs", jobs.size());
        result.put("openJobs", jobs.stream().filter(j -> j.getStatus() == JobStatus.OPEN).count());
        result.put("totalApplications", allApplications.size());

        // Applications grouped by pipeline status
        Map<String, Long> byStatus = allApplications.stream()
                .collect(Collectors.groupingBy(a -> a.getStatus().name(), Collectors.counting()));
        // Ensure every status is present, even with 0 count, so the frontend chart is stable
        for (ApplicationStatus s : ApplicationStatus.values()) {
            byStatus.putIfAbsent(s.name(), 0L);
        }
        result.put("applicationsByStatus", byStatus);

        // Average AI match score across all scored applications
        OptionalDouble avgScore = allApplications.stream()
                .filter(a -> a.getMatchScore() != null)
                .mapToInt(JobApplication::getMatchScore)
                .average();
        result.put("averageMatchScore", avgScore.isPresent() ? Math.round(avgScore.getAsDouble() * 10.0) / 10.0 : null);

        // Applications with no score yet (AI scoring failed/pending)
        long unscored = allApplications.stream().filter(a -> a.getMatchScore() == null).count();
        result.put("unscoredApplications", unscored);

        // Per-job breakdown: applicant count + average score, sorted by most applicants first
        List<Map<String, Object>> perJob = jobs.stream().map(job -> {
            List<JobApplication> apps = applicationRepository.findByJobOrderByMatchScoreDesc(job);
            OptionalDouble jobAvg = apps.stream()
                    .filter(a -> a.getMatchScore() != null)
                    .mapToInt(JobApplication::getMatchScore)
                    .average();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("jobId", job.getId());
            row.put("title", job.getTitle());
            row.put("status", job.getStatus().name());
            row.put("applicantCount", apps.size());
            row.put("averageScore", jobAvg.isPresent() ? Math.round(jobAvg.getAsDouble() * 10.0) / 10.0 : null);
            row.put("topScore", apps.stream()
                    .filter(a -> a.getMatchScore() != null)
                    .mapToInt(JobApplication::getMatchScore)
                    .max().stream().boxed().findFirst().orElse(null));
            return row;
        })
        .sorted((a, b) -> Integer.compare((int) b.get("applicantCount"), (int) a.get("applicantCount")))
        .collect(Collectors.toList());

        result.put("jobBreakdown", perJob);

        return result;
    }
}
