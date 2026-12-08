package com.hospital.management.prescription.repository;

import com.hospital.management.prescription.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<Prescription> findByStatusOrderByCreatedAtAsc(Prescription.Status status);
}
