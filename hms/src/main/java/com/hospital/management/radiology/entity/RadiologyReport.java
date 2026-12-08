package com.hospital.management.radiology.entity;

import com.hospital.management.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "radiology_reports")
@Getter
@Setter
@NoArgsConstructor
public class RadiologyReport extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private RadiologyRequest request;

    @Column(nullable = false, length = 4000)
    private String findings;

    @Column(nullable = false, length = 2000)
    private String impression;

    @Column(name = "radiologist_name", nullable = false, length = 120)
    private String radiologistName;
}
