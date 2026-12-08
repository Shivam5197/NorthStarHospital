package com.hospital.management.emergency.repository;

import com.hospital.management.emergency.entity.EmergencyCase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmergencyCaseRepository extends JpaRepository<EmergencyCase, Long> {
    List<EmergencyCase> findAllByOrderByCreatedAtDesc();
}
