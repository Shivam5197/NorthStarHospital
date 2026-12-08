package com.hospital.management.admission.service;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.admission.repository.AdmissionRepository;
import com.hospital.management.bed.entity.Bed;
import com.hospital.management.bed.entity.BedAllocation;
import com.hospital.management.bed.repository.BedAllocationRepository;
import com.hospital.management.bed.repository.BedRepository;
import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.common.util.Money;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AdmissionService {
    private final AdmissionRepository admissionRepository;
    private final BedRepository bedRepository;
    private final BedAllocationRepository allocationRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final BillingService billingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CodeGenerator codeGenerator;

    @Transactional
    public Admission admit(Long patientId, Long doctorId, Long bedId, String diagnosis) {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw BusinessException.badRequest("Admission diagnosis is required.");
        }
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> BusinessException.notFound("Patient not found."));
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> BusinessException.notFound("Doctor not found."));
        Bed bed = bedRepository.lockById(bedId)
                .orElseThrow(() -> BusinessException.notFound("Bed not found."));
        if (bed.getStatus() != Bed.Status.AVAILABLE) {
            throw BusinessException.conflict("Bed " + bed.getBedNumber() + " is not available.");
        }
        bed.setStatus(Bed.Status.OCCUPIED);
        Admission admission = new Admission();
        admission.setAdmissionCode(codeGenerator.next("ADM"));
        admission.setPatient(patient);
        admission.setDoctor(doctor);
        admission.setWard(bed.getWard());
        admission.setBed(bed);
        admission.setDiagnosis(diagnosis.trim());
        admission.setStatus(Admission.Status.ADMITTED);
        admission.setAdmittedAt(HospitalClock.now());
        Admission saved = admissionRepository.save(admission);
        BedAllocation allocation = new BedAllocation();
        allocation.setBed(bed);
        allocation.setAdmission(saved);
        allocation.setPatient(patient);
        allocation.setStartedAt(saved.getAdmittedAt());
        allocation.setActive(true);
        allocationRepository.save(allocation);
        notificationService.notify(patient.getUser(), "ADMISSION", "Admitted",
                "You have been admitted to " + bed.getWard().getName() + ", bed " + bed.getBedNumber() + ".");
        auditService.record("ADMITTED", "Admission", saved.getAdmissionCode(), bed.getWard().getName() + " " + bed.getBedNumber());
        return saved;
    }

    @Transactional
    public Admission transfer(Long admissionId, Long newBedId) {
        Admission admission = open(admissionId);
        Bed next = bedRepository.lockById(newBedId)
                .orElseThrow(() -> BusinessException.notFound("Bed not found."));
        if (next.getId().equals(admission.getBed().getId())) {
            throw BusinessException.badRequest("Choose a different bed.");
        }
        if (next.getStatus() != Bed.Status.AVAILABLE) {
            throw BusinessException.conflict("That bed is no longer available.");
        }
        next.setStatus(Bed.Status.OCCUPIED);
        Bed previous = bedRepository.lockById(admission.getBed().getId()).orElseThrow();
        previous.setStatus(Bed.Status.AVAILABLE);
        allocationRepository.findByAdmissionIdAndActiveTrue(admission.getId()).ifPresent(current -> {
            current.setActive(false);
            current.setEndedAt(HospitalClock.now());
        });
        admission.setBed(next);
        admission.setWard(next.getWard());
        admission.setStatus(Admission.Status.ADMITTED);
        BedAllocation allocation = new BedAllocation();
        allocation.setBed(next);
        allocation.setAdmission(admission);
        allocation.setPatient(admission.getPatient());
        allocation.setStartedAt(HospitalClock.now());
        allocation.setActive(true);
        allocationRepository.save(allocation);
        auditService.record("TRANSFERRED", "Admission", admission.getAdmissionCode(), next.getWard().getName() + " " + next.getBedNumber());
        return admission;
    }

    @Transactional
    public Admission discharge(Long admissionId, String summary) {
        if (summary == null || summary.isBlank()) {
            throw BusinessException.badRequest("A discharge summary is required.");
        }
        Admission admission = open(admissionId);
        admission.setStatus(Admission.Status.DISCHARGED);
        admission.setDischargedAt(HospitalClock.now());
        admission.setDischargeSummary(summary.trim());
        allocationRepository.findByAdmissionIdAndActiveTrue(admission.getId()).ifPresent(current -> {
            current.setActive(false);
            current.setEndedAt(admission.getDischargedAt());
        });
        Bed bed = bedRepository.lockById(admission.getBed().getId()).orElseThrow();
        bed.setStatus(Bed.Status.AVAILABLE);
        long days = ChronoUnit.DAYS.between(admission.getAdmittedAt().toLocalDate(), admission.getDischargedAt().toLocalDate());
        if (days < 1) {
            days = 1;
        }
        billingService.addCharge(admission.getPatient(), admission, "BED",
                admission.getWard().getName() + " · " + days + " day(s)", (int) days, admission.getWard().getDailyRate());
        notificationService.notify(admission.getPatient().getUser(), "DISCHARGE", "Discharged",
                "Discharge summary is ready for " + admission.getAdmissionCode() + ".");
        auditService.record("DISCHARGED", "Admission", admission.getAdmissionCode(), days + " day(s)");
        return admission;
    }

    private Admission open(Long id) {
        Admission admission = admissionRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Admission not found."));
        if (admission.getStatus() == Admission.Status.DISCHARGED) {
            throw BusinessException.badRequest("This admission is already closed.");
        }
        return admission;
    }

    public String money(java.math.BigDecimal value) {
        return Money.scale(value).toPlainString();
    }
}
