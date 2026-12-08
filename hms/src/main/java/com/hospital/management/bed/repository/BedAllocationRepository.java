package com.hospital.management.bed.repository;

import com.hospital.management.bed.entity.BedAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BedAllocationRepository extends JpaRepository<BedAllocation, Long> {
    Optional<BedAllocation> findByAdmissionIdAndActiveTrue(Long admissionId);
}
