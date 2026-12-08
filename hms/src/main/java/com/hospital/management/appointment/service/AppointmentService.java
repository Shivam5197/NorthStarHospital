package com.hospital.management.appointment.service;

import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.entity.DoctorLeave;
import com.hospital.management.doctor.entity.DoctorSchedule;
import com.hospital.management.doctor.repository.DoctorLeaveRepository;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.doctor.repository.DoctorScheduleRepository;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorLeaveRepository leaveRepository;
    private final PatientRepository patientRepository;
    private final PatientAccess patientAccess;
    private final BillingService billingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CodeGenerator codeGenerator;
    private final CurrentUser currentUser;

    @Value("${app.cancel-window-hours:2}")
    private int cancelWindowHours;

    public List<LocalDateTime> openSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> BusinessException.notFound("Doctor not found."));
        if (onLeave(doctor, date)) {
            return List.of();
        }
        List<DoctorSchedule> schedules = scheduleRepository.findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek().getValue());
        List<LocalDateTime> slots = new ArrayList<>();
        LocalDateTime now = HospitalClock.now();
        for (DoctorSchedule schedule : schedules) {
            LocalTime cursor = schedule.getStartTime();
            while (cursor.isBefore(schedule.getEndTime())) {
                LocalDateTime slot = LocalDateTime.of(date, cursor);
                if (slot.isAfter(now) && !appointmentRepository.existsBySlotKey(slotKey(doctorId, slot))) {
                    slots.add(slot);
                }
                cursor = cursor.plusMinutes(schedule.getSlotMinutes());
            }
        }
        return slots;
    }

    @Transactional
    public Appointment book(Long patientId, Long doctorId, LocalDateTime slot, String reason) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> BusinessException.notFound("Patient not found."));
        assertCanBook(patient);
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> BusinessException.notFound("Doctor not found."));
        if (!doctor.isActive()) {
            throw BusinessException.badRequest("This doctor is not accepting appointments.");
        }
        validateSlot(doctor, slot);
        String key = slotKey(doctor.getId(), slot);
        if (appointmentRepository.existsBySlotKey(key)) {
            throw BusinessException.conflict("That slot is already booked. Choose another time.");
        }
        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(codeGenerator.next("APT"));
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDateTime(slot);
        appointment.setReason(reason == null ? "" : reason.trim());
        appointment.setStatus(Appointment.Status.SCHEDULED);
        appointment.setSlotKey(key);
        Appointment saved = appointmentRepository.save(appointment);
        notificationService.notify(patient.getUser(), "APPOINTMENT", "Appointment confirmed",
                saved.getAppointmentCode() + " with " + doctor.getUser().fullName() + " on " + slot);
        notificationService.notify(doctor.getUser(), "APPOINTMENT", "New appointment",
                patient.fullName() + " booked " + slot);
        auditService.record("APPOINTMENT_BOOKED", "Appointment", saved.getAppointmentCode(), slot.toString());
        return saved;
    }

    @Transactional
    public Appointment cancel(Long id) {
        Appointment appointment = get(id);
        assertCanModify(appointment);
        if (!appointment.isOpen()) {
            throw BusinessException.badRequest("This appointment can no longer be cancelled.");
        }
        boolean staff = currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.DOCTOR);
        if (!staff && HospitalClock.now().isAfter(appointment.getAppointmentDateTime().minusHours(cancelWindowHours))) {
            throw BusinessException.badRequest("Patients can cancel only more than " + cancelWindowHours + " hours before the appointment. Please contact reception.");
        }
        appointment.setStatus(Appointment.Status.CANCELLED);
        appointment.setSlotKey(null);
        notificationService.notify(appointment.getPatient().getUser(), "APPOINTMENT", "Appointment cancelled",
                appointment.getAppointmentCode() + " was cancelled.");
        auditService.record("APPOINTMENT_CANCELLED", "Appointment", appointment.getAppointmentCode(), "");
        return appointment;
    }

    @Transactional
    public Appointment reschedule(Long id, LocalDateTime slot) {
        Appointment appointment = get(id);
        assertCanModify(appointment);
        if (!appointment.isOpen()) {
            throw BusinessException.badRequest("Only an open appointment can be rescheduled.");
        }
        boolean staff = currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST);
        if (!staff && HospitalClock.now().isAfter(appointment.getAppointmentDateTime().minusHours(cancelWindowHours))) {
            throw BusinessException.badRequest("This appointment is inside the " + cancelWindowHours + " hour change window.");
        }
        validateSlot(appointment.getDoctor(), slot);
        String key = slotKey(appointment.getDoctor().getId(), slot);
        if (appointmentRepository.existsBySlotKey(key)) {
            throw BusinessException.conflict("That slot is already booked.");
        }
        appointment.setSlotKey(null);
        appointmentRepository.flush();
        appointment.setAppointmentDateTime(slot);
        appointment.setSlotKey(key);
        appointment.setStatus(Appointment.Status.SCHEDULED);
        notificationService.notify(appointment.getPatient().getUser(), "APPOINTMENT", "Appointment rescheduled",
                appointment.getAppointmentCode() + " moved to " + slot);
        auditService.record("APPOINTMENT_RESCHEDULED", "Appointment", appointment.getAppointmentCode(), slot.toString());
        return appointment;
    }

    @Transactional
    public Appointment checkIn(Long id) {
        Appointment appointment = get(id);
        if (appointment.getStatus() != Appointment.Status.SCHEDULED) {
            throw BusinessException.badRequest("Only a scheduled visit can be checked in.");
        }
        appointment.setStatus(Appointment.Status.CHECKED_IN);
        appointment.setCheckedInAt(HospitalClock.now());
        auditService.record("CHECKED_IN", "Appointment", appointment.getAppointmentCode(), "");
        return appointment;
    }

    @Transactional
    public Appointment updateStatus(Long id, Appointment.Status status) {
        Appointment appointment = get(id);
        if (status == Appointment.Status.COMPLETED) {
            return complete(id);
        }
        if (status == Appointment.Status.CANCELLED) {
            return cancel(id);
        }
        appointment.setStatus(status);
        return appointment;
    }

    @Transactional
    public Appointment complete(Long id) {
        Appointment appointment = get(id);
        Doctor doctor = currentUser.requireDoctor();
        if (!appointment.getDoctor().getId().equals(doctor.getId()) && !currentUser.hasAny(RoleName.ADMIN, RoleName.SUPER_ADMIN)) {
            throw BusinessException.forbidden("You can only complete your own consultations.");
        }
        if (appointment.getStatus() == Appointment.Status.CANCELLED || appointment.getStatus() == Appointment.Status.COMPLETED) {
            throw BusinessException.badRequest("This appointment is already closed.");
        }
        appointment.setStatus(Appointment.Status.COMPLETED);
        billingService.addCharge(appointment.getPatient(), null, "CONSULTATION",
                "Consultation · " + doctor.getUser().fullName(), 1, doctor.getConsultationFee());
        notificationService.notify(appointment.getPatient().getUser(), "APPOINTMENT", "Consultation completed",
                "Your visit " + appointment.getAppointmentCode() + " is complete. A consultation charge has been added to your bill.");
        auditService.record("APPOINTMENT_COMPLETED", "Appointment", appointment.getAppointmentCode(), "");
        return appointment;
    }

    public Appointment get(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Appointment not found."));
        patientAccess.assertCanView(appointment.getPatient());
        return appointment;
    }

    private void assertCanBook(Patient patient) {
        if (currentUser.hasRole(RoleName.PATIENT)) {
            if (!currentUser.requirePatient().getId().equals(patient.getId())) {
                throw BusinessException.forbidden("You can only book for yourself.");
            }
            return;
        }
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.DOCTOR)) {
            throw BusinessException.forbidden("You cannot book appointments.");
        }
    }

    private void assertCanModify(Appointment appointment) {
        patientAccess.assertCanView(appointment.getPatient());
        if (currentUser.hasRole(RoleName.PATIENT)
                && !currentUser.requirePatient().getId().equals(appointment.getPatient().getId())) {
            throw BusinessException.forbidden("You can only change your own appointments.");
        }
    }

    private void validateSlot(Doctor doctor, LocalDateTime slot) {
        if (slot == null || !slot.isAfter(HospitalClock.now())) {
            throw BusinessException.badRequest("Choose a future appointment slot.");
        }
        if (onLeave(doctor, slot.toLocalDate())) {
            throw BusinessException.badRequest("The doctor is on leave that day.");
        }
        boolean inside = scheduleRepository.findByDoctorIdAndDayOfWeek(doctor.getId(), slot.getDayOfWeek().getValue())
                .stream()
                .anyMatch(schedule -> !slot.toLocalTime().isBefore(schedule.getStartTime())
                        && slot.toLocalTime().isBefore(schedule.getEndTime()));
        if (!inside) {
            throw BusinessException.badRequest("That time is outside the doctor's working hours.");
        }
    }

    private boolean onLeave(Doctor doctor, LocalDate date) {
        return !leaveRepository
                .findByDoctorIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(doctor.getId(), date, date)
                .isEmpty();
    }

    public static String slotKey(Long doctorId, LocalDateTime slot) {
        return doctorId + "|" + slot;
    }
}
