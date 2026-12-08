package com.hospital.management.insurance.repository;

import com.hospital.management.insurance.entity.InsuranceClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InsuranceClaimRepository extends JpaRepository<InsuranceClaim, Long> {
    List<InsuranceClaim> findAllByOrderByCreatedAtDesc();
}
