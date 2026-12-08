package com.hospital.management.nursing.entity;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.common.entity.BaseEntity;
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
@Table(name = "nursing_notes")
@Getter
@Setter
@NoArgsConstructor
public class NursingNote extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admission_id")
    private Admission admission;

    @Column(name = "author_username", length = 80)
    private String authorUsername;

    @Column(nullable = false, length = 2000)
    private String note;
}
