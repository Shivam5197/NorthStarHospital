package com.hospital.management.nursing.entity;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.common.entity.BaseEntity;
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
@Table(name = "medication_admins")
@Getter
@Setter
@NoArgsConstructor
public class MedicationAdmin extends BaseEntity {
    public enum Status { GIVEN, HELD, REFUSED }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admission_id", nullable = false)
    private Admission admission;

    @Column(name = "medicine_name", nullable = false, length = 160)
    private String medicineName;

    @Column(nullable = false, length = 80)
    private String dose;

    @Column(name = "given_by", length = 80)
    private String givenBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.GIVEN;

    @Column(length = 300)
    private String notes;

    @Column(name = "given_at", nullable = false)
    private LocalDateTime givenAt;
}
