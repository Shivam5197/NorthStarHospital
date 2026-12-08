package com.hospital.management.medicalrecord.entity;

import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.common.entity.BaseEntity;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.patient.entity.Patient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medical_records")
@Getter
@Setter
@NoArgsConstructor
public class MedicalRecord extends BaseEntity {
    @Column(name = "record_code", nullable = false, unique = true, length = 30)
    private String recordCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    @Column(name = "chief_complaint", length = 500)
    private String chiefComplaint;

    @Column(name = "clinical_notes", length = 4000)
    private String clinicalNotes;

    @Column(name = "diagnosis_summary", length = 1000)
    private String diagnosisSummary;

    @Column(name = "treatment_plan", length = 2000)
    private String treatmentPlan;
}
