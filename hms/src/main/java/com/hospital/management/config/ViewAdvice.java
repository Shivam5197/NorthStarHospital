package com.hospital.management.config;

import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.security.HospitalUserDetails;
import com.hospital.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
@RequiredArgsConstructor
public class ViewAdvice {
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @ModelAttribute("hospitalName")
    public String hospitalName() {
        return "Northstar Multi-Speciality Hospital";
    }

    @ModelAttribute("viewer")
    public Map<String, Object> viewer() {
        Map<String, Object> model = new HashMap<>();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof HospitalUserDetails details) {
            userRepository.findById(details.getUser().getId()).ifPresent(user -> {
                model.put("user", user);
                model.put("unread", notificationService.unread(user));
                model.put("role", user.getRoles().stream().findFirst().map(role -> role.getName().name()).orElse(""));
            });
        }
        return model;
    }
}
