package com.hospital.management.radiology.repository;

import com.hospital.management.radiology.entity.RadiologyRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RadiologyRequestRepository extends JpaRepository<RadiologyRequest, Long> {
    List<RadiologyRequest> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<RadiologyRequest> findAllByOrderByCreatedAtDesc();
}
