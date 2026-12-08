package com.hospital.management.api;

import com.hospital.management.appointment.service.AppointmentService;
import com.hospital.management.common.response.ApiResponse;
import com.hospital.management.dashboard.DashboardService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Hospital")
public class HospitalApiController {
    private final PatientRepository patientRepository;
    private final PatientAccess patientAccess;
    private final AppointmentService appointmentService;
    private final DashboardService dashboardService;
    private final PaymentService paymentService;

    public record BookRequest(@NotNull Long patientId, @NotNull Long doctorId,
                              @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime slot,
                              String reason) {}

    public record WebhookRequest(@NotBlank String reference, @NotBlank String status, @NotBlank String signature) {}

    @GetMapping("/dashboard")
    @Operation(summary = "Role-wide operational counts")
    public ApiResponse<DashboardService.Stats> dashboard() {
        return ApiResponse.ok(dashboardService.stats(), "Dashboard");
    }

    @GetMapping("/patients/{id}")
    @Operation(summary = "Patient profile, scoped to the caller's authority")
    public ApiResponse<Map<String, Object>> patient(@PathVariable Long id) {
        Patient patient = patientRepository.findById(id).orElseThrow(
                () -> com.hospital.management.common.exception.BusinessException.notFound("Patient not found."));
        patientAccess.assertCanView(patient);
        return ApiResponse.ok(Map.of(
                "id", patient.getId(),
                "patientCode", patient.getPatientCode(),
                "name", patient.fullName(),
                "bloodGroup", patient.getBloodGroup() == null ? "" : patient.getBloodGroup(),
                "allergies", patient.getAllergies() == null ? "" : patient.getAllergies()
        ), "Patient");
    }

    @GetMapping("/doctors/{id}/slots")
    @Operation(summary = "Open consultation slots for a doctor on a date")
    public ApiResponse<?> slots(@PathVariable Long id, @org.springframework.web.bind.annotation.RequestParam
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.ok(appointmentService.openSlots(id, date), "Slots");
    }

    @PostMapping("/appointments")
    @Operation(summary = "Book an appointment. Rejects double-booking.")
    public ApiResponse<?> book(@RequestBody BookRequest request) {
        var appointment = appointmentService.book(request.patientId(), request.doctorId(), request.slot(), request.reason());
        return ApiResponse.ok(Map.of("code", appointment.getAppointmentCode(), "when", appointment.getAppointmentDateTime()), "Booked");
    }

    @PostMapping("/payments/initiate/{invoiceId}")
    @Operation(summary = "Start a gateway payment. Does not trust the browser for success.")
    public ApiResponse<?> pay(@PathVariable Long invoiceId) {
        var started = paymentService.initiate(invoiceId);
        return ApiResponse.ok(Map.of(
                "paymentCode", started.payment().getPaymentCode(),
                "reference", started.payment().getGatewayReference(),
                "checkoutUrl", started.checkoutUrl()
        ), "Payment started");
    }

    @PostMapping("/payments/webhook")
    @Operation(summary = "Idempotent gateway webhook. Signature is checked, then status is re-fetched.")
    public ApiResponse<?> webhook(@RequestBody WebhookRequest request) {
        var payment = paymentService.handleWebhook(request.reference(), request.status(), request.signature());
        return ApiResponse.ok(Map.of("paymentCode", payment.getPaymentCode(), "status", payment.getStatus()), "Processed");
    }
}
