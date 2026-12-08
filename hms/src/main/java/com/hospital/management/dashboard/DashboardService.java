package com.hospital.management.dashboard;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.admission.repository.AdmissionRepository;
import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.bed.entity.Bed;
import com.hospital.management.bed.repository.BedRepository;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.common.util.Money;
import com.hospital.management.department.entity.Department;
import com.hospital.management.department.repository.DepartmentRepository;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.payment.entity.Payment;
import com.hospital.management.payment.repository.PaymentRepository;
import com.hospital.management.staff.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final StaffRepository staffRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final BedRepository bedRepository;
    private final PaymentRepository paymentRepository;
    private final LabRequestRepository labRequestRepository;
    private final DepartmentRepository departmentRepository;

    public record Stats(long patients, long doctors, long staff, long appointmentsToday, long admissions,
                        long bedsAvailable, long bedsOccupied, BigDecimal monthRevenue, long pendingPayments,
                        long openLabs) {}

    public record DeptStat(String name, long doctors) {}

    public Stats stats() {
        LocalDate today = HospitalClock.today();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        long todayCount = appointmentRepository.findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(start, end).size();
        BigDecimal revenue = paymentRepository.findByStatus(Payment.Status.SUCCESS).stream()
                .filter(payment -> payment.getPaidAt() != null && payment.getPaidAt().getMonth() == today.getMonth()
                        && payment.getPaidAt().getYear() == today.getYear())
                .map(Payment::getAmount)
                .reduce(Money.ZERO, BigDecimal::add);
        long openLabs = labRequestRepository.findByStatusInOrderByCreatedAtAsc(List.of(
                LabRequest.Status.REQUESTED, LabRequest.Status.ACCEPTED, LabRequest.Status.IN_PROGRESS)).size();
        return new Stats(
                patientRepository.count(),
                doctorRepository.count(),
                staffRepository.count(),
                todayCount,
                admissionRepository.countByStatus(Admission.Status.ADMITTED),
                bedRepository.countByStatus(Bed.Status.AVAILABLE),
                bedRepository.countByStatus(Bed.Status.OCCUPIED),
                revenue,
                paymentRepository.findByStatus(Payment.Status.PENDING).size(),
                openLabs
        );
    }

    public List<Appointment> todayAppointments() {
        LocalDate today = HospitalClock.today();
        return appointmentRepository.findByAppointmentDateTimeBetweenOrderByAppointmentDateTimeAsc(
                today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    public List<DeptStat> departments() {
        List<DeptStat> stats = new ArrayList<>();
        for (Department department : departmentRepository.findAll()) {
            long doctors = doctorRepository.findAll().stream()
                    .filter(doctor -> doctor.getDepartment().getId().equals(department.getId()))
                    .count();
            stats.add(new DeptStat(department.getName(), doctors));
        }
        return stats;
    }

    public Map<String, Long> doctorLoad() {
        Map<String, Long> load = new LinkedHashMap<>();
        for (Doctor doctor : doctorRepository.findByActiveTrueOrderByDoctorCodeAsc()) {
            long count = appointmentRepository.findByDoctorIdOrderByAppointmentDateTimeDesc(doctor.getId()).stream()
                    .filter(appointment -> appointment.getStatus() == Appointment.Status.COMPLETED)
                    .count();
            load.put(doctor.getUser().fullName(), count);
        }
        return load;
    }
}
