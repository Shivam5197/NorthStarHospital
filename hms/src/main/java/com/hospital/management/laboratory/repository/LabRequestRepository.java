package com.hospital.management.laboratory.repository;

import com.hospital.management.laboratory.entity.LabRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabRequestRepository extends JpaRepository<LabRequest, Long> {
    List<LabRequest> findByStatusInOrderByCreatedAtAsc(List<LabRequest.Status> statuses);
    List<LabRequest> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
