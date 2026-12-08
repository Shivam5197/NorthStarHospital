package com.hospital.management.security;

import com.hospital.management.user.entity.User;
import com.hospital.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {
    public static final int MAX_ATTEMPTS = 5;
    private final UserRepository userRepository;

    @EventListener
    @Transactional
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        String username = event.getAuthentication().getName();
        userRepository.findByUsername(username).ifPresent(user -> {
            if (user.getStatus() == User.Status.LOCKED) {
                return;
            }
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
            if (user.getFailedLoginAttempts() >= MAX_ATTEMPTS) {
                user.setStatus(User.Status.LOCKED);
            }
        });
    }

    @EventListener
    @Transactional
    public void onSuccess(AuthenticationSuccessEvent event) {
        if (!(event.getAuthentication().getPrincipal() instanceof HospitalUserDetails details)) {
            return;
        }
        userRepository.findById(details.getUser().getId()).ifPresent(user -> {
            if (user.getFailedLoginAttempts() != 0) {
                user.setFailedLoginAttempts(0);
            }
        });
    }
}
