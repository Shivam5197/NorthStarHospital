package com.hospital.management.bed.entity;

import com.hospital.management.common.entity.BaseEntity;
import com.hospital.management.ward.entity.Ward;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "beds", uniqueConstraints = @UniqueConstraint(columnNames = {"ward_id", "bed_number"}))
@Getter
@Setter
@NoArgsConstructor
public class Bed extends BaseEntity {
    public enum Status { AVAILABLE, OCCUPIED, MAINTENANCE }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ward_id", nullable = false)
    private Ward ward;

    @Column(name = "bed_number", nullable = false, length = 20)
    private String bedNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.AVAILABLE;
}
