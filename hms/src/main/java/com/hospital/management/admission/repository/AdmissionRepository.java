package com.hospital.management.admission.repository;

import com.hospital.management.admission.entity.Admission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    List<Admission> findByStatusOrderByAdmittedAtDesc(Admission.Status status);
    List<Admission> findByPatientIdOrderByAdmittedAtDesc(Long patientId);
    boolean existsByDoctorIdAndPatientId(Long doctorId, Long patientId);
    long countByStatus(Admission.Status status);
}
