package com.hospital.management.medicalrecord.service;

import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.entity.LabTest;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabTestRepository;
import com.hospital.management.medicalrecord.entity.Diagnosis;
import com.hospital.management.medicalrecord.entity.MedicalRecord;
import com.hospital.management.medicalrecord.repository.DiagnosisRepository;
import com.hospital.management.medicalrecord.repository.MedicalRecordRepository;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.prescription.entity.Prescription;
import com.hospital.management.prescription.entity.PrescriptionItem;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.radiology.entity.RadiologyRequest;
import com.hospital.management.radiology.repository.RadiologyRequestRepository;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClinicalService {
    private final MedicalRecordRepository medicalRecordRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final LabRequestRepository labRequestRepository;
    private final LabTestRepository labTestRepository;
    private final RadiologyRequestRepository radiologyRequestRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final PatientAccess patientAccess;
    private final CurrentUser currentUser;
    private final CodeGenerator codeGenerator;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional
    public MedicalRecord recordConsultation(Long patientId, Long appointmentId, String complaint, String notes,
                                            String diagnosis, String plan) {
        Doctor doctor = currentUser.requireDoctor();
        Patient patient = loadVisible(patientId);
        Appointment appointment = null;
        if (appointmentId != null) {
            appointment = appointmentRepository.findById(appointmentId)
                    .orElseThrow(() -> BusinessException.notFound("Appointment not found."));
            if (!appointment.getDoctor().getId().equals(doctor.getId())) {
                throw BusinessException.forbidden("This appointment belongs to another doctor.");
            }
            if (appointment.getStatus() == Appointment.Status.SCHEDULED || appointment.getStatus() == Appointment.Status.CHECKED_IN) {
                appointment.setStatus(Appointment.Status.IN_PROGRESS);
            }
        }
        MedicalRecord record = new MedicalRecord();
        record.setRecordCode(codeGenerator.next("REC"));
        record.setPatient(patient);
        record.setDoctor(doctor);
        record.setAppointment(appointment);
        record.setChiefComplaint(complaint);
        record.setClinicalNotes(notes);
        record.setDiagnosisSummary(diagnosis);
        record.setTreatmentPlan(plan);
        MedicalRecord saved = medicalRecordRepository.save(record);
        if (diagnosis != null && !diagnosis.isBlank()) {
            Diagnosis dx = new Diagnosis();
            dx.setMedicalRecord(saved);
            dx.setPatient(patient);
            dx.setDescription(diagnosis.trim());
            diagnosisRepository.save(dx);
        }
        auditService.record("CLINICAL_NOTE", "MedicalRecord", saved.getRecordCode(), patient.getPatientCode());
        return saved;
    }

    @Transactional
    public Prescription prescribe(Long patientId, Long recordId, String notes, String medicine, String dosage,
                                  String frequency, int days, String instructions) {
        Doctor doctor = currentUser.requireDoctor();
        Patient patient = loadVisible(patientId);
        if (medicine == null || medicine.isBlank() || dosage == null || dosage.isBlank()) {
            throw BusinessException.badRequest("Medicine name and dosage are required.");
        }
        if (days < 1) {
            throw BusinessException.badRequest("Duration must be at least one day.");
        }
        Prescription prescription = new Prescription();
        prescription.setPrescriptionCode(codeGenerator.next("RX"));
        prescription.setPatient(patient);
        prescription.setDoctor(doctor);
        if (recordId != null) {
            prescription.setMedicalRecord(medicalRecordRepository.findById(recordId).orElse(null));
        }
        prescription.setNotes(notes);
        prescription.setStatus(Prescription.Status.ACTIVE);
        PrescriptionItem item = new PrescriptionItem();
        item.setPrescription(prescription);
        item.setMedicineName(medicine.trim());
        item.setDosage(dosage.trim());
        item.setFrequency(frequency == null || frequency.isBlank() ? "As directed" : frequency.trim());
        item.setDurationDays(days);
        item.setInstructions(instructions);
        prescription.getItems().add(item);
        Prescription saved = prescriptionRepository.save(prescription);
        notificationService.notify(patient.getUser(), "PRESCRIPTION", "New prescription",
                saved.getPrescriptionCode() + ": " + item.getMedicineName() + " " + item.getDosage());
        auditService.record("PRESCRIPTION_CREATED", "Prescription", saved.getPrescriptionCode(), item.getMedicineName());
        return saved;
    }

    @Transactional
    public LabRequest requestLab(Long patientId, Long testId, String notes) {
        Doctor doctor = currentUser.requireDoctor();
        Patient patient = loadVisible(patientId);
        LabTest test = labTestRepository.findById(testId)
                .orElseThrow(() -> BusinessException.notFound("Laboratory test not found."));
        LabRequest request = new LabRequest();
        request.setRequestCode(codeGenerator.next("LAB"));
        request.setPatient(patient);
        request.setDoctor(doctor);
        request.setTest(test);
        request.setClinicalNotes(notes);
        request.setStatus(LabRequest.Status.REQUESTED);
        LabRequest saved = labRequestRepository.save(request);
        notificationService.notify(patient.getUser(), "LAB", "Laboratory test ordered",
                test.getName() + " (" + saved.getRequestCode() + ") has been requested.");
        auditService.record("LAB_REQUESTED", "LabRequest", saved.getRequestCode(), test.getName());
        return saved;
    }

    @Transactional
    public RadiologyRequest requestImaging(Long patientId, RadiologyRequest.Modality modality, String bodyPart, String notes) {
        Doctor doctor = currentUser.requireDoctor();
        Patient patient = loadVisible(patientId);
        RadiologyRequest request = new RadiologyRequest();
        request.setRequestCode(codeGenerator.next("RAD"));
        request.setPatient(patient);
        request.setDoctor(doctor);
        request.setModality(modality);
        request.setBodyPart(bodyPart);
        request.setClinicalNotes(notes);
        request.setStatus(RadiologyRequest.Status.REQUESTED);
        RadiologyRequest saved = radiologyRequestRepository.save(request);
        notificationService.notify(patient.getUser(), "RADIOLOGY", "Imaging requested",
                modality + " " + bodyPart + " (" + saved.getRequestCode() + ")");
        auditService.record("IMAGING_REQUESTED", "RadiologyRequest", saved.getRequestCode(), modality.name());
        return saved;
    }

    private Patient loadVisible(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> BusinessException.notFound("Patient not found."));
        patientAccess.assertCanView(patient);
        return patient;
    }
}
