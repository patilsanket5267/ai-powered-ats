package com.ats.service;

import com.ats.entity.RecruiterProfile;
import com.ats.entity.User;
import com.ats.repository.RecruiterProfileRepository;
import com.ats.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecruiterService {

    private final RecruiterProfileRepository recruiterProfileRepository;
    private final UserRepository userRepository;

    public RecruiterProfile getProfile(User user) {
        return recruiterProfileRepository.findByUser(user)
                .orElseGet(() -> recruiterProfileRepository.save(
                        RecruiterProfile.builder().user(user).build()));
    }

    public RecruiterProfile updateProfile(User user, String fullName, RecruiterProfile updates) {
        if (fullName != null && !fullName.isBlank()) {
            user.setFullName(fullName);
            userRepository.save(user);
        }

        RecruiterProfile profile = getProfile(user);
        profile.setCompanyName(updates.getCompanyName());
        profile.setCompanyWebsite(updates.getCompanyWebsite());
        profile.setPhone(updates.getPhone());
        profile.setBio(updates.getBio());
        return recruiterProfileRepository.save(profile);
    }
}
