package com.hospital.management.appointment.service;

import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;

    @Transactional
    public Appointment bookAppointment(Appointment appointment) {
        // Check for double booking
        List<Appointment> existing = appointmentRepository.findByDoctorIdAndAppointmentDateTimeBetween(
                appointment.getDoctor().getId(),
                appointment.getAppointmentDateTime().minusMinutes(30),
                appointment.getAppointmentDateTime().plusMinutes(30)
        );
        if (!existing.isEmpty()) {
            throw new IllegalStateException("Doctor is not available at this time");
        }
        appointment.setAppointmentId("APT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        return appointmentRepository.save(appointment);
    }

    public Appointment getAppointment(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }

    public List<Appointment> getPatientAppointments(Long patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }
}
