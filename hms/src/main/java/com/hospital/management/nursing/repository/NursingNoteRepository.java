package com.hospital.management.nursing.repository;

import com.hospital.management.nursing.entity.NursingNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NursingNoteRepository extends JpaRepository<NursingNote, Long> {
    List<NursingNote> findByAdmissionIdOrderByCreatedAtDesc(Long admissionId);
}
