package com.hospital.management.nursing.repository;

import com.hospital.management.nursing.entity.MedicationAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicationAdminRepository extends JpaRepository<MedicationAdmin, Long> {
    List<MedicationAdmin> findByAdmissionIdOrderByGivenAtDesc(Long admissionId);
}
