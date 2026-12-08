package com.hospital.management.doctor.repository;

import com.hospital.management.doctor.entity.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {
    List<DoctorSchedule> findByDoctorIdAndDayOfWeek(Long doctorId, int dayOfWeek);
    List<DoctorSchedule> findByDoctorId(Long doctorId);
}
