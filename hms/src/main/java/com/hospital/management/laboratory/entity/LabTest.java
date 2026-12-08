package com.hospital.management.laboratory.entity;

import com.hospital.management.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "laboratory_tests")
@Getter
@Setter
@NoArgsConstructor
public class LabTest extends BaseEntity {
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(length = 40)
    private String unit;

    @Column(name = "reference_range", length = 120)
    private String referenceRange;

    @Column(nullable = false)
    private boolean active = true;
}
