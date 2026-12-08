package com.hospital.management.operationtheatre.entity;

import com.hospital.management.common.entity.BaseEntity;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.patient.entity.Patient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "surgeries")
@Getter
@Setter
@NoArgsConstructor
public class Surgery extends BaseEntity {
    public enum Status { SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED }

    @Column(name = "surgery_code", nullable = false, unique = true, length = 30)
    private String surgeryCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "theatre_id", nullable = false)
    private OperationTheatre theatre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surgeon_id", nullable = false)
    private Doctor surgeon;

    @Column(name = "anaesthetist_name", length = 120)
    private String anaesthetistName;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(name = "procedure_name", nullable = false, length = 200)
    private String procedureName;

    @Column(name = "pre_op_notes", length = 2000)
    private String preOpNotes;

    @Column(name = "post_op_notes", length = 2000)
    private String postOpNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.SCHEDULED;
}
