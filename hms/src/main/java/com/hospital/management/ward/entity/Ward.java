package com.hospital.management.ward.entity;

import com.hospital.management.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "wards")
@Getter
@Setter
@NoArgsConstructor
public class Ward extends BaseEntity {
    public enum Type { GENERAL, PRIVATE, SEMI_PRIVATE, ICU, EMERGENCY, RECOVERY }

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "ward_type", nullable = false, length = 20)
    private Type wardType;

    @Column(name = "floor_label", length = 20)
    private String floorLabel;

    @Column(name = "daily_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyRate;
}
