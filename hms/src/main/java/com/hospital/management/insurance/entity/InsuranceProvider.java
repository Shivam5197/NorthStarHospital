package com.hospital.management.insurance.entity;

import com.hospital.management.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "insurance_providers")
@Getter
@Setter
@NoArgsConstructor
public class InsuranceProvider extends BaseEntity {
    @Column(nullable = false, unique = true, length = 160)
    private String name;

    @Column(length = 30)
    private String phone;

    @Column(length = 160)
    private String email;
}
