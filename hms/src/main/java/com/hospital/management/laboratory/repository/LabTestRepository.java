package com.hospital.management.laboratory.repository;

import com.hospital.management.laboratory.entity.LabTest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    List<LabTest> findByActiveTrueOrderByCategoryAscNameAsc();
}
