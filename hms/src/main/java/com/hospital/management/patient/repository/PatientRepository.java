package com.hospital.management.patient.repository;

import com.hospital.management.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPatientCode(String patientCode);
    Optional<Patient> findByUserId(Long userId);
    boolean existsByPhone(String phone);

    @Query("""
        select p from Patient p
        where lower(p.firstName) like lower(concat('%', :q, '%'))
           or lower(p.lastName) like lower(concat('%', :q, '%'))
           or lower(p.patientCode) like lower(concat('%', :q, '%'))
           or p.phone like concat('%', :q, '%')
        order by p.lastName, p.firstName
        """)
    List<Patient> search(@Param("q") String q);
}
