package com.hospital.management.patient.service;

import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private PatientService patientService;

    @Test
    void registerPatient_shouldGeneratePatientId() {
        Patient patient = new Patient();
        patient.setBloodGroup("O+");
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        Patient saved = patientService.registerPatient(patient);
        assertNotNull(saved.getPatientId());
        assertTrue(saved.getPatientId().startsWith("PAT-"));
    }
}
