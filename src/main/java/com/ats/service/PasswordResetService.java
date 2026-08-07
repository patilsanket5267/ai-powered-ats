package com.ats.service;

import com.ats.entity.PasswordResetToken;
import com.ats.entity.User;
import com.ats.repository.PasswordResetTokenRepository;
import com.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    private static final int EXPIRY_MINUTES = 30;

    /**
     * Kicks off a password reset. Always appears to succeed to the caller (even if the
     * email isn't registered) so this endpoint can't be used to enumerate valid accounts.
     */
    public void requestReset(String email) {
        userRepository.findByEmail(email).ifPresentOrElse(user -> {
            tokenRepository.deleteByUser(user);

            String token = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();

            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .token(token)
                    .user(user)
                    .expiresAt(LocalDateTime.now().plusMinutes(EXPIRY_MINUTES))
                    .build();
            tokenRepository.save(resetToken);

            notificationService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), token);
        }, () -> log.info("Password reset requested for unregistered email: {}", email));
    }

    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset code"));

        if (resetToken.isExpired()) {
            tokenRepository.delete(resetToken);
            throw new IllegalArgumentException("This reset code has expired. Please request a new one.");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        tokenRepository.delete(resetToken);
    }
}
