package com.hospital.management.staff.repository;

import com.hospital.management.staff.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    List<Staff> findAllByOrderByEmployeeCodeAsc();
}
