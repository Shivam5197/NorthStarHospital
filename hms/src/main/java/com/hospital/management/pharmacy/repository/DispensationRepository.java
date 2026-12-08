package com.hospital.management.pharmacy.repository;

import com.hospital.management.pharmacy.entity.Dispensation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DispensationRepository extends JpaRepository<Dispensation, Long> {
    List<Dispensation> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
