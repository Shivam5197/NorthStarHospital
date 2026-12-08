package com.hospital.management.patient.service;

import com.hospital.management.admission.repository.AdmissionRepository;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.medicalrecord.repository.MedicalRecordRepository;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PatientAccess {
    private final CurrentUser currentUser;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    public void assertCanView(Patient patient) {
        if (currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST,
                RoleName.NURSE, RoleName.LAB_TECHNICIAN, RoleName.PHARMACIST,
                RoleName.ACCOUNTANT, RoleName.RADIOLOGIST)) {
            return;
        }
        if (currentUser.hasRole(RoleName.DOCTOR)) {
            Doctor doctor = currentUser.requireDoctor();
            boolean allowed = appointmentRepository.existsByDoctorIdAndPatientId(doctor.getId(), patient.getId())
                    || admissionRepository.existsByDoctorIdAndPatientId(doctor.getId(), patient.getId())
                    || medicalRecordRepository.existsByDoctorIdAndPatientId(doctor.getId(), patient.getId());
            if (!allowed) {
                throw BusinessException.forbidden("Doctors can only open records for patients in their care.");
            }
            return;
        }
        if (currentUser.hasRole(RoleName.PATIENT)) {
            Patient mine = currentUser.requirePatient();
            if (!mine.getId().equals(patient.getId())) {
                throw BusinessException.forbidden("You can only view your own hospital record.");
            }
            return;
        }
        throw BusinessException.forbidden("You do not have access to this patient.");
    }

    public void assertCanRegisterOrEdit() {
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.PATIENT)) {
            throw BusinessException.forbidden("You cannot update patient registration.");
        }
    }
}
