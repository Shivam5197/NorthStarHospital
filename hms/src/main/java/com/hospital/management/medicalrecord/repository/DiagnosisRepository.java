package com.hospital.management.medicalrecord.repository;

import com.hospital.management.medicalrecord.entity.Diagnosis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {
    List<Diagnosis> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
