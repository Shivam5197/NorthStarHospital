package com.hospital.management.patient.controller;

import com.hospital.management.common.response.ApiResponse;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @PostMapping
    public ResponseEntity<ApiResponse<Patient>> register(@RequestBody Patient patient) {
        Patient saved = patientService.registerPatient(patient);
        return ResponseEntity.ok(ApiResponse.success(saved, "Patient registered successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Patient>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(patientService.getPatientById(id), "Patient found"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Patient>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(patientService.getAllPatients(), "Patients retrieved"));
    }
}
