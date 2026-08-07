package com.ats.service;

import com.ats.entity.ApplicationStatus;
import com.ats.entity.JobApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final JavaMailSender mailSender;

    @Value("${notifications.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    /**
     * Sends the candidate a confirmation email the moment they apply to a job.
     * Best-effort: failures are logged and swallowed, never block the application.
     */
    public void notifyApplicationReceived(JobApplication application) {
        if (!emailEnabled) {
            log.debug("Email notifications disabled; skipping 'application received' email for application {}", application.getId());
            return;
        }

        try {
            String toEmail = application.getCandidate().getUser().getEmail();
            String candidateName = application.getCandidate().getUser().getFullName();
            String jobTitle = application.getJob().getTitle();

            String body = """
                    Application Received

                    Hello %s,

                    Your application for %s has been received.

                    We'll notify you here as soon as there's an update on your application status.

                    — Hirewise ATS
                    """.formatted(candidateName, jobTitle);

            send(toEmail, "Application Received: " + jobTitle, body);
            log.info("Sent 'application received' email to {} for application {}", toEmail, application.getId());

        } catch (Exception e) {
            log.error("Failed to send 'application received' email for application {}: {}",
                    application.getId(), e.getMessage());
        }
    }

    /**
     * Sends the candidate an email when their application status changes.
     * Best-effort: any failure (bad SMTP config, network issue) is logged and
     * swallowed so it never blocks the status update itself.
     */
    public void notifyStatusChange(JobApplication application, ApplicationStatus newStatus) {
        if (!emailEnabled) {
            log.debug("Email notifications disabled; skipping notification for application {}", application.getId());
            return;
        }

        try {
            String toEmail = application.getCandidate().getUser().getEmail();
            String candidateName = application.getCandidate().getUser().getFullName();
            String jobTitle = application.getJob().getTitle();

            String subject = subjectFor(newStatus, jobTitle);
            String body = bodyFor(candidateName, jobTitle, newStatus);

            send(toEmail, subject, body);
            log.info("Sent status-change email to {} for application {}", toEmail, application.getId());

        } catch (Exception e) {
            log.error("Failed to send status-change email for application {}: {}",
                    application.getId(), e.getMessage());
        }
    }

    /**
     * Sends a candidate/recruiter a password reset code. Best-effort like the others,
     * but here a failure is surfaced (thrown) since without the email the person is stuck.
     */
    public void sendPasswordResetEmail(String toEmail, String fullName, String token) {
        if (!emailEnabled) {
            log.warn("Email notifications disabled; cannot send password reset email to {}. " +
                    "Reset token (for manual/dev use): {}", toEmail, token);
            return;
        }

        String body = """
                Password Reset Requested

                Hello %s,

                We received a request to reset your Hirewise password.

                Your reset code is: %s

                Enter this code on the Reset Password screen along with your new password.
                This code expires in 30 minutes. If you didn't request this, you can safely ignore this email.

                — Hirewise ATS
                """.formatted(fullName, token);

        send(toEmail, "Reset your Hirewise password", body);
    }

    private void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    private String subjectFor(ApplicationStatus status, String jobTitle) {
        return switch (status) {
            case INTERVIEW -> "You're shortlisted for an interview — " + jobTitle;
            case OFFER -> "You've received an offer — " + jobTitle;
            case HIRED -> "Congratulations, you're hired! — " + jobTitle;
            case REJECTED -> "Update on your application — " + jobTitle;
            case SCREENING -> "Your application is under review — " + jobTitle;
            case APPLIED -> "Application Received: " + jobTitle;
        };
    }

    private String bodyFor(String candidateName, String jobTitle, ApplicationStatus status) {
        String headline = switch (status) {
            case SCREENING -> "Your application is being reviewed.";
            case INTERVIEW -> "Congratulations!";
            case OFFER -> "Congratulations — you have an offer!";
            case HIRED -> "Congratulations, welcome aboard!";
            case REJECTED -> "Application update";
            case APPLIED -> "Application Received";
        };

        String message = switch (status) {
            case SCREENING -> "Your application is now being reviewed by the recruiting team.";
            case INTERVIEW -> "You have been shortlisted for Interview.";
            case OFFER -> "You have received an offer for this role. Please check with the recruiter for next steps.";
            case HIRED -> "You have been marked as hired for this role. Welcome to the team!";
            case REJECTED -> "The recruiter has decided to move forward with other candidates for this role.";
            case APPLIED -> "Your application has been received.";
        };

        return """
                %s

                Hello %s,

                %s

                Job: %s
                Status: %s

                — Hirewise ATS
                """.formatted(headline, candidateName, message, jobTitle, status.name());
    }
}
