package com.hospital.management.radiology.repository;

import com.hospital.management.radiology.entity.RadiologyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RadiologyReportRepository extends JpaRepository<RadiologyReport, Long> {
    Optional<RadiologyReport> findByRequestId(Long requestId);
}
