package com.hospital.management.nursing.repository;

import com.hospital.management.nursing.entity.VitalSign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VitalSignRepository extends JpaRepository<VitalSign, Long> {
    List<VitalSign> findByAdmissionIdOrderByRecordedAtDesc(Long admissionId);
}
