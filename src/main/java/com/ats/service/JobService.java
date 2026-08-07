package com.ats.service;

import com.ats.entity.Job;
import com.ats.entity.User;
import com.ats.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;

    public Job createJob(User recruiter, Job job) {
        job.setRecruiter(recruiter);
        return jobRepository.save(job);
    }

    /**
     * Browse open jobs with optional keyword search (matches title/description/requirements,
     * case-insensitive) and location filter, paginated.
     */
    public com.ats.dto.PageResponse<Job> searchOpenJobs(String keyword, String location, int page, int size) {
        List<Job> openJobs = jobRepository.findByStatus(com.ats.entity.JobStatus.OPEN);

        List<Job> filtered = openJobs.stream()
                .filter(j -> keyword == null || keyword.isBlank() || matchesKeyword(j, keyword))
                .filter(j -> location == null || location.isBlank()
                        || (j.getLocation() != null && j.getLocation().toLowerCase().contains(location.toLowerCase())))
                .collect(java.util.stream.Collectors.toList());

        return com.ats.dto.PageResponse.of(filtered, page, size);
    }

    private boolean matchesKeyword(Job job, String keyword) {
        String k = keyword.toLowerCase();
        return (job.getTitle() != null && job.getTitle().toLowerCase().contains(k))
                || (job.getDescription() != null && job.getDescription().toLowerCase().contains(k))
                || (job.getRequirements() != null && job.getRequirements().toLowerCase().contains(k));
    }

    public List<Job> getAllOpenJobs() {
        return jobRepository.findByStatus(com.ats.entity.JobStatus.OPEN);
    }

    public Job getJobById(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));
    }

    public List<Job> getJobsByRecruiter(User recruiter) {
        return jobRepository.findByRecruiter(recruiter);
    }

    public Job updateJob(Long id, User recruiter, Job updated) {
        Job existing = getJobById(id);

        if (!existing.getRecruiter().getId().equals(recruiter.getId())) {
            throw new SecurityException("You do not own this job posting");
        }

        existing.setTitle(updated.getTitle());
        existing.setDescription(updated.getDescription());
        existing.setRequirements(updated.getRequirements());
        existing.setLocation(updated.getLocation());
        existing.setStatus(updated.getStatus());

        return jobRepository.save(existing);
    }

    public void deleteJob(Long id, User recruiter) {
        Job existing = getJobById(id);

        if (!existing.getRecruiter().getId().equals(recruiter.getId())) {
            throw new SecurityException("You do not own this job posting");
        }

        jobRepository.delete(existing);
    }
}
