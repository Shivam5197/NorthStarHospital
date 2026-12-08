package com.hospital.management.user.service;

import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.department.entity.Department;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.entity.DoctorSchedule;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.doctor.repository.DoctorScheduleRepository;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.security.CurrentUser;
import com.hospital.management.staff.entity.Staff;
import com.hospital.management.staff.repository.StaffRepository;
import com.hospital.management.user.entity.Role;
import com.hospital.management.user.entity.User;
import com.hospital.management.user.repository.RoleRepository;
import com.hospital.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserAccountService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final CodeGenerator codeGenerator;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final StaffRepository staffRepository;
    private final CurrentUser currentUser;

    @Value("${app.demo-expose-reset-link:false}")
    private boolean exposeResetLink;

    @Transactional
    public Patient registerPatient(String username, String email, String rawPassword,
                                   String firstName, String lastName, String phone, String gender,
                                   LocalDate dob, String bloodGroup, String address,
                                   String allergies, String history, String conditions,
                                   String emergencyName, String emergencyPhone) {
        validatePassword(rawPassword);
        ensureUnique(username, email);
        User user = newUser(username, email, rawPassword, firstName, lastName, phone, RoleName.PATIENT);
        Patient patient = new Patient();
        patient.setPatientCode(codeGenerator.next("PAT"));
        patient.setUser(user);
        patient.setFirstName(firstName.trim());
        patient.setLastName(lastName.trim());
        patient.setGender(gender);
        patient.setDateOfBirth(dob);
        patient.setBloodGroup(blankToNull(bloodGroup));
        patient.setPhone(phone);
        patient.setEmail(email.trim().toLowerCase());
        patient.setAddress(blankToNull(address));
        patient.setAllergies(blankToNull(allergies));
        patient.setMedicalHistory(blankToNull(history));
        patient.setExistingConditions(blankToNull(conditions));
        patient.setEmergencyContactName(blankToNull(emergencyName));
        patient.setEmergencyContactPhone(blankToNull(emergencyPhone));
        patient.setStatus(Patient.Status.ACTIVE);
        Patient saved = patientRepository.save(patient);
        auditService.record("PATIENT_REGISTERED", "Patient", saved.getPatientCode(), saved.fullName());
        notificationService.notify(user, "WELCOME", "Welcome to Northstar",
                "Your patient ID is " + saved.getPatientCode() + ". You can book appointments from your portal.");
        return saved;
    }

    @Transactional
    public Doctor createDoctor(String username, String email, String rawPassword, String firstName, String lastName,
                               String phone, Department department, String specialization, String qualifications,
                               int experienceYears, BigDecimal fee) {
        assertAdmin();
        validatePassword(rawPassword);
        ensureUnique(username, email);
        User user = newUser(username, email, rawPassword, firstName, lastName, phone, RoleName.DOCTOR);
        Doctor doctor = new Doctor();
        doctor.setDoctorCode(codeGenerator.next("DOC"));
        doctor.setUser(user);
        doctor.setDepartment(department);
        doctor.setSpecialization(specialization);
        doctor.setQualifications(qualifications);
        doctor.setExperienceYears(experienceYears);
        doctor.setConsultationFee(fee);
        doctor.setActive(true);
        Doctor saved = doctorRepository.save(doctor);
        for (int day = 1; day <= 6; day++) {
            DoctorSchedule schedule = new DoctorSchedule();
            schedule.setDoctor(saved);
            schedule.setDayOfWeek(day);
            schedule.setStartTime(LocalTime.of(9, 0));
            schedule.setEndTime(LocalTime.of(17, 0));
            schedule.setSlotMinutes(30);
            scheduleRepository.save(schedule);
        }
        auditService.record("DOCTOR_CREATED", "Doctor", saved.getDoctorCode(), saved.getUser().fullName());
        return saved;
    }

    @Transactional
    public Staff createStaff(String username, String email, String rawPassword, String firstName, String lastName,
                             String phone, RoleName role, Department department, String designation, String shift) {
        assertAdmin();
        if (role == RoleName.PATIENT || role == RoleName.SUPER_ADMIN || role == RoleName.DOCTOR) {
            throw BusinessException.badRequest("Use the dedicated screens for patients, doctors, and super admins.");
        }
        if (role == RoleName.ADMIN && !currentUser.hasRole(RoleName.SUPER_ADMIN)) {
            throw BusinessException.forbidden("Only a super admin can create administrative accounts.");
        }
        validatePassword(rawPassword);
        ensureUnique(username, email);
        User user = newUser(username, email, rawPassword, firstName, lastName, phone, role);
        Staff staff = new Staff();
        staff.setEmployeeCode(codeGenerator.next("STF"));
        staff.setUser(user);
        staff.setDepartment(department);
        staff.setDesignation(designation);
        staff.setShiftName(shift);
        staff.setActive(true);
        Staff saved = staffRepository.save(staff);
        auditService.record("STAFF_CREATED", "Staff", saved.getEmployeeCode(), user.fullName() + " / " + role);
        return saved;
    }

    @Transactional
    public String startReset(String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return null;
        }
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        user.setResetTokenHash(sha256(token));
        user.setResetTokenExpiry(HospitalClock.now().plusMinutes(30));
        notificationService.notify(user, "PASSWORD_RESET", "Password reset",
                "A password reset was requested. The link expires in 30 minutes.");
        auditService.record(user, "PASSWORD_RESET_REQUESTED", "User", user.getUsername(), "Reset token issued");
        return exposeResetLink ? token : null;
    }

    @Transactional
    public void resetPassword(String token, String rawPassword) {
        validatePassword(rawPassword);
        User user = userRepository.findByResetTokenHash(sha256(token))
                .orElseThrow(() -> BusinessException.badRequest("This reset link is invalid."));
        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(HospitalClock.now())) {
            throw BusinessException.badRequest("This reset link has expired.");
        }
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setResetTokenHash(null);
        user.setResetTokenExpiry(null);
        user.setFailedLoginAttempts(0);
        if (user.getStatus() == User.Status.LOCKED) {
            user.setStatus(User.Status.ACTIVE);
        }
        auditService.record(user, "PASSWORD_RESET", "User", user.getUsername(), "Password changed");
    }

    @Transactional
    public void setStatus(Long userId, User.Status status) {
        if (!currentUser.hasRole(RoleName.SUPER_ADMIN)) {
            throw BusinessException.forbidden("Only a super admin can activate or lock accounts.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.notFound("User not found."));
        user.setStatus(status);
        if (status == User.Status.ACTIVE) {
            user.setFailedLoginAttempts(0);
        }
        auditService.record("ACCOUNT_STATUS", "User", user.getUsername(), status.name());
    }

    private void assertAdmin() {
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN)) {
            throw BusinessException.forbidden("Only an administrator can create staff accounts.");
        }
    }

    private User newUser(String username, String email, String rawPassword, String firstName, String lastName,
                         String phone, RoleName roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> BusinessException.badRequest("Role is not configured: " + roleName));
        User user = new User();
        user.setUsername(username.trim().toLowerCase());
        user.setEmail(email.trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setPhone(phone);
        user.setStatus(User.Status.ACTIVE);
        user.setRoles(Set.of(role));
        return userRepository.save(user);
    }

    private void ensureUnique(String username, String email) {
        if (userRepository.existsByUsername(username.trim().toLowerCase())) {
            throw BusinessException.conflict("That username is already registered.");
        }
        if (userRepository.existsByEmail(email.trim().toLowerCase())) {
            throw BusinessException.conflict("That email is already registered.");
        }
    }

    public static void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8 || rawPassword.chars().noneMatch(Character::isDigit)) {
            throw BusinessException.badRequest("Password must be at least 8 characters and include a number.");
        }
    }

    private static String sha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
