package com.hospital.management.medicalrecord.repository;

import com.hospital.management.medicalrecord.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    boolean existsByDoctorIdAndPatientId(Long doctorId, Long patientId);
}
