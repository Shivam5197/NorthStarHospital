package com.hospital.management.laboratory.repository;

import com.hospital.management.laboratory.entity.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LabResultRepository extends JpaRepository<LabResult, Long> {
    Optional<LabResult> findByRequestId(Long requestId);
}
