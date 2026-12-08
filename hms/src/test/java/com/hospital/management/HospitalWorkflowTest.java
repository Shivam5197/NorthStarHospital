package com.hospital.management;

import com.hospital.management.admission.service.AdmissionService;
import com.hospital.management.appointment.service.AppointmentService;
import com.hospital.management.bed.entity.Bed;
import com.hospital.management.bed.repository.BedRepository;
import com.hospital.management.billing.entity.Invoice;
import com.hospital.management.billing.repository.InvoiceRepository;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.department.repository.DepartmentRepository;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.integration.paymentgateway.PaymentGatewayClient;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabTestRepository;
import com.hospital.management.laboratory.service.LaboratoryService;
import com.hospital.management.medicalrecord.service.ClinicalService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.payment.entity.Payment;
import com.hospital.management.payment.service.PaymentService;
import com.hospital.management.pharmacy.entity.Medicine;
import com.hospital.management.pharmacy.repository.MedicineRepository;
import com.hospital.management.pharmacy.service.PharmacyService;
import com.hospital.management.prescription.entity.Prescription;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.reports.DocumentService;
import com.hospital.management.user.service.UserAccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HospitalWorkflowTest {
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired UserAccountService accounts;
    @Autowired AppointmentService appointmentService;
    @Autowired ClinicalService clinicalService;
    @Autowired LaboratoryService laboratoryService;
    @Autowired PharmacyService pharmacyService;
    @Autowired AdmissionService admissionService;
    @Autowired PaymentService paymentService;
    @Autowired DocumentService documentService;
    @Autowired PatientRepository patientRepository;
    @Autowired DoctorRepository doctorRepository;
    @Autowired DepartmentRepository departmentRepository;
    @Autowired BedRepository bedRepository;
    @Autowired InvoiceRepository invoiceRepository;
    @Autowired LabRequestRepository labRequestRepository;
    @Autowired LabTestRepository labTestRepository;
    @Autowired MedicineRepository medicineRepository;
    @Autowired PrescriptionRepository prescriptionRepository;

    @MockBean PaymentGatewayClient gateway;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void publicPagesLoginAndApiGate() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(post("/login").with(csrf()).param("username", "reception").param("password", "nope"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("patient.anita").password("Northstar#1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void registersAPatientAndRejectsADuplicate() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("username", "patient.neel")
                        .param("email", "neel@example.com")
                        .param("password", "Clinic#21")
                        .param("firstName", "Neel")
                        .param("lastName", "Joshi")
                        .param("phone", "9000001111")
                        .param("gender", "Male")
                        .param("dateOfBirth", "1992-03-03")
                        .param("bloodGroup", "O-"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        assertThat(patientRepository.findAll().stream().anyMatch(p -> "Neel".equals(p.getFirstName()))).isTrue();
        mvc.perform(post("/register").with(csrf())
                        .param("username", "patient.neel")
                        .param("email", "other@example.com")
                        .param("password", "Clinic#21")
                        .param("firstName", "Neel")
                        .param("lastName", "Joshi")
                        .param("phone", "9000001112")
                        .param("gender", "Male")
                        .param("dateOfBirth", "1992-03-03"))
                .andExpect(status().isConflict());
        assertThatThrownBy(() -> accounts.registerPatient("shorty", "short@example.com", "tiny",
                "A", "B", "1", "Female", LocalDate.of(2000, 1, 1), null, null, null, null, null, null, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void patientCannotOpenAnotherChartAndDoctorSeesOnlyTheirPatients() throws Exception {
        Patient sneha = patientRepository.findAll().stream().filter(p -> "Sneha".equals(p.getFirstName())).findFirst().orElseThrow();
        mvc.perform(get("/patients/" + sneha.getId()).with(SecurityMockMvcRequestPostProcessors.user("patient.anita").roles("PATIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/patients").with(SecurityMockMvcRequestPostProcessors.user("patient.anita").roles("PATIENT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my"));
        String body = mvc.perform(get("/patients").with(SecurityMockMvcRequestPostProcessors.user("dr.sharma").roles("DOCTOR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("Anita");
        assertThat(body).doesNotContain("Sneha");
    }

    @Test
    @Transactional
    void createsADoctorBooksOnceAndRejectsTheSameSlot() {
        as("admin");
        var department = departmentRepository.findAll().get(0);
        var created = accounts.createDoctor("dr.rao", "rao@northstar.hospital", "Clinic#21",
                "Leela", "Rao", "9811112222", department, "Paediatrics", "MBBS, MD", 8, new BigDecimal("900"));
        assertThat(created.getDoctorCode()).startsWith("DOC");

        as("reception");
        Patient anita = byName("Anita");
        Doctor sharma = doctor("dr.sharma");
        LocalDateTime slot = nextMorning();
        var booked = appointmentService.book(anita.getId(), sharma.getId(), slot, "Wheeze review");
        assertThat(booked.getAppointmentCode()).startsWith("APT");
        assertThatThrownBy(() -> appointmentService.book(anita.getId(), sharma.getId(), slot, "Again"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already booked");
        as("reception");
        appointmentService.cancel(booked.getId());
        assertThat(appointmentService.get(booked.getId()).getStatus().name()).isEqualTo("CANCELLED");
    }

    @Test
    @Transactional
    void prescriptionLabResultStockAndPdf() {
        as("dr.sharma");
        Patient anita = byName("Anita");
        clinicalService.recordConsultation(anita.getId(), null, "Wheeze", "Mild bronchospasm", "Asthma", "Inhaler");
        Prescription prescription = clinicalService.prescribe(anita.getId(), null, "Review", "Salbutamol inhaler",
                "2 puffs", "Twice daily", 7, "Shake before use");
        byte[] pdf = documentService.prescription(prescriptionRepository.findById(prescription.getId()).orElseThrow());
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");

        LabRequest ordered = clinicalService.requestLab(anita.getId(), labTestRepository.findAll().get(0).getId(), "Repeat count");
        as("lab");
        laboratoryService.accept(ordered.getId());
        laboratoryService.submitResult(ordered.getId(), "7.2", "Within range");
        assertThat(labRequestRepository.findById(ordered.getId()).orElseThrow().getStatus().name()).isEqualTo("COMPLETED");

        as("pharmacy");
        Medicine amlodipine = medicineRepository.findAll().stream()
                .filter(m -> m.getName().contains("Amlodipine")).findFirst().orElseThrow();
        int before = pharmacyService.onHand(amlodipine);
        Prescription waiting = prescriptionRepository.findAll().stream()
                .filter(rx -> "Imran".equals(rx.getPatient().getFirstName())).findFirst().orElseThrow();
        pharmacyService.dispense(waiting.getId(), amlodipine.getId(), 2);
        assertThat(pharmacyService.onHand(amlodipine)).isEqualTo(before - 2);
        assertThatThrownBy(() -> pharmacyService.dispense(waiting.getId(), amlodipine.getId(), 10_000))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @Transactional
    void refusesAnOccupiedBed() {
        Bed occupied = bedRepository.findAll().stream()
                .filter(bed -> bed.getStatus() == Bed.Status.OCCUPIED).findFirst().orElseThrow();
        Patient anita = byName("Anita");
        Doctor sharma = doctor("dr.sharma");
        assertThatThrownBy(() -> admissionService.admit(anita.getId(), sharma.getId(), occupied.getId(), "Observation"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not available");
    }

    @Test
    @Transactional
    void verifiesPaymentFromTheGatewayNotTheBrowser() {
        as("patient.anita");
        Invoice invoice = invoiceRepository.findAll().stream()
                .filter(row -> "Anita".equals(row.getPatient().getFirstName())).findFirst().orElseThrow();
        when(gateway.createPayment(anyString(), any(), anyString()))
                .thenReturn(new PaymentGatewayClient.GatewayPayment("ref-fail", "PENDING", "http://gateway.test/fail"))
                .thenReturn(new PaymentGatewayClient.GatewayPayment("ref-ok", "PENDING", "http://gateway.test/ok"));
        when(gateway.fetchStatus("ref-fail")).thenReturn(new PaymentGatewayClient.GatewayStatus("ref-fail", "FAILED", invoice.getPatientPayable()));
        when(gateway.fetchStatus("ref-ok")).thenReturn(new PaymentGatewayClient.GatewayStatus("ref-ok", "SUCCESS", invoice.getPatientPayable()));
        when(gateway.refund(eq("ref-ok"), any(), anyString())).thenReturn(new PaymentGatewayClient.GatewayRefund("rf-1", "SUCCESS"));

        PaymentService.StartedPayment failedStart = paymentService.initiate(invoice.getId());
        Payment failed = paymentService.verifyAndApply(failedStart.payment().getGatewayReference());
        assertThat(failed.getStatus()).isEqualTo(Payment.Status.FAILED);

        PaymentService.StartedPayment okStart = paymentService.initiate(invoice.getId());
        Payment paid = paymentService.verifyAndApply("ref-ok");
        Payment again = paymentService.verifyAndApply("ref-ok");
        assertThat(paid.getStatus()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(again.getId()).isEqualTo(paid.getId());
        assertThat(paid.getGatewayReference()).isEqualTo("ref-ok");
        assertThat(okStart.payment().getGatewayReference()).isEqualTo("ref-ok");

        String signature = paymentService.sign("ref-ok", "SUCCESS");
        paymentService.handleWebhook("ref-ok", "SUCCESS", signature);
        assertThatThrownBy(() -> paymentService.handleWebhook("ref-ok", "SUCCESS", "not-a-signature"))
                .isInstanceOf(BusinessException.class);

        paymentService.refund(paid.getId(), "Duplicate collection");
        assertThat(paymentService.verifyAndApply("ref-ok").getStatus()).isEqualTo(Payment.Status.REFUNDED);

        byte[] invoicePdf = documentService.invoice(invoice, java.util.List.of(paid));
        assertThat(new String(invoicePdf, 0, 4)).isEqualTo("%PDF");
    }

    private void as(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "n/a", java.util.List.of()));
    }

    private Patient byName(String first) {
        return patientRepository.findAll().stream().filter(p -> first.equals(p.getFirstName())).findFirst().orElseThrow();
    }

    private Doctor doctor(String username) {
        return doctorRepository.findAll().stream()
                .filter(d -> username.equals(d.getUser().getUsername())).findFirst().orElseThrow();
    }

    private LocalDateTime nextMorning() {
        LocalDate day = HospitalClock.today().plusDays(1);
        while (day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            day = day.plusDays(1);
        }
        return LocalDateTime.of(day, LocalTime.of(10, 0));
    }
}
