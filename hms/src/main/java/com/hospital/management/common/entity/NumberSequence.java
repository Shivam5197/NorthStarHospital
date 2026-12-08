package com.hospital.management.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "number_sequences")
@Getter
@Setter
@NoArgsConstructor
public class NumberSequence {
    @Id
    @Column(length = 40)
    private String name;

    @Column(name = "next_value", nullable = false)
    private long nextValue;
}
