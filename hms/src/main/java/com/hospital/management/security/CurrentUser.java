package com.hospital.management.security;

import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.user.entity.User;
import com.hospital.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public User requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw BusinessException.forbidden("Sign in required.");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> BusinessException.forbidden("Sign in required."));
    }

    public boolean hasRole(RoleName role) {
        User user = requireUser();
        return user.getRoles().stream().anyMatch(r -> r.getName() == role);
    }

    public boolean hasAny(RoleName... roles) {
        User user = requireUser();
        for (RoleName role : roles) {
            if (user.getRoles().stream().anyMatch(r -> r.getName() == role)) {
                return true;
            }
        }
        return false;
    }

    public Patient requirePatient() {
        User user = requireUser();
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> BusinessException.notFound("No patient profile is linked to this login."));
    }

    public Doctor requireDoctor() {
        User user = requireUser();
        return doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> BusinessException.notFound("No doctor profile is linked to this login."));
    }
}
