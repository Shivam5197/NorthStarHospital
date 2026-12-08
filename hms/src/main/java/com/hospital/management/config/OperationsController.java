package com.hospital.management.config;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.admission.repository.AdmissionRepository;
import com.hospital.management.admission.service.AdmissionService;
import com.hospital.management.bed.repository.BedRepository;
import com.hospital.management.billing.entity.Invoice;
import com.hospital.management.billing.repository.InvoiceRepository;
import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.common.util.Money;
import com.hospital.management.department.repository.DepartmentRepository;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.emergency.entity.EmergencyCase;
import com.hospital.management.emergency.repository.EmergencyCaseRepository;
import com.hospital.management.insurance.entity.InsuranceClaim;
import com.hospital.management.insurance.entity.InsuranceProvider;
import com.hospital.management.insurance.repository.InsuranceClaimRepository;
import com.hospital.management.insurance.repository.InsuranceProviderRepository;
import com.hospital.management.inventory.entity.InventoryItem;
import com.hospital.management.inventory.repository.InventoryItemRepository;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabResultRepository;
import com.hospital.management.laboratory.service.LaboratoryService;
import com.hospital.management.nursing.entity.MedicationAdmin;
import com.hospital.management.nursing.entity.NursingNote;
import com.hospital.management.nursing.entity.VitalSign;
import com.hospital.management.nursing.repository.MedicationAdminRepository;
import com.hospital.management.nursing.repository.NursingNoteRepository;
import com.hospital.management.nursing.repository.VitalSignRepository;
import com.hospital.management.operationtheatre.entity.Surgery;
import com.hospital.management.operationtheatre.repository.OperationTheatreRepository;
import com.hospital.management.operationtheatre.repository.SurgeryRepository;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.payment.repository.PaymentRepository;
import com.hospital.management.payment.repository.RefundRepository;
import com.hospital.management.payment.service.PaymentService;
import com.hospital.management.pharmacy.repository.MedicineRepository;
import com.hospital.management.pharmacy.service.PharmacyService;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.radiology.repository.RadiologyReportRepository;
import com.hospital.management.radiology.repository.RadiologyRequestRepository;
import com.hospital.management.radiology.service.RadiologyService;
import com.hospital.management.reports.DocumentService;
import com.hospital.management.security.CurrentUser;
import com.hospital.management.staff.repository.StaffRepository;
import com.hospital.management.user.entity.User;
import com.hospital.management.user.repository.UserRepository;
import com.hospital.management.user.service.UserAccountService;
import com.hospital.management.ward.repository.WardRepository;
import com.hospital.management.common.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class OperationsController {
    private final LabRequestRepository labRequestRepository;
    private final LabResultRepository labResultRepository;
    private final LaboratoryService laboratoryService;
    private final RadiologyRequestRepository radiologyRequestRepository;
    private final RadiologyReportRepository radiologyReportRepository;
    private final RadiologyService radiologyService;
    private final MedicineRepository medicineRepository;
    private final PharmacyService pharmacyService;
    private final PrescriptionRepository prescriptionRepository;
    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final AdmissionRepository admissionRepository;
    private final AdmissionService admissionService;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final EmergencyCaseRepository emergencyCaseRepository;
    private final CodeGenerator codeGenerator;
    private final OperationTheatreRepository theatreRepository;
    private final SurgeryRepository surgeryRepository;
    private final VitalSignRepository vitalSignRepository;
    private final NursingNoteRepository nursingNoteRepository;
    private final MedicationAdminRepository medicationAdminRepository;
    private final InvoiceRepository invoiceRepository;
    private final BillingService billingService;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final InsuranceProviderRepository insuranceProviderRepository;
    private final InsuranceClaimRepository insuranceClaimRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final StaffRepository staffRepository;
    private final DepartmentRepository departmentRepository;
    private final UserAccountService accounts;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final DocumentService documentService;
    private final PatientAccess patientAccess;
    private final CurrentUser currentUser;

    @GetMapping("/lab")
    public String lab(Model model) {
        model.addAttribute("title", "Laboratory");
        model.addAttribute("nav", "lab");
        model.addAttribute("requests", labRequestRepository.findAll());
        return "lab";
    }

    @PostMapping("/lab/{id}/accept")
    public String acceptLab(@PathVariable Long id, RedirectAttributes redirect) {
        laboratoryService.accept(id);
        redirect.addFlashAttribute("success", "Request accepted.");
        return "redirect:/lab";
    }

    @PostMapping("/lab/{id}/result")
    public String labResult(@PathVariable Long id, @RequestParam String value, @RequestParam(required = false) String remarks,
                            RedirectAttributes redirect) {
        laboratoryService.submitResult(id, value, remarks);
        redirect.addFlashAttribute("success", "Result filed and patient notified.");
        return "redirect:/lab";
    }

    @GetMapping("/radiology")
    public String radiology(Model model) {
        model.addAttribute("title", "Radiology");
        model.addAttribute("nav", "radiology");
        model.addAttribute("requests", radiologyRequestRepository.findAllByOrderByCreatedAtDesc());
        return "radiology";
    }

    @PostMapping("/radiology/{id}/report")
    public String radReport(@PathVariable Long id, @RequestParam String findings, @RequestParam String impression,
                            RedirectAttributes redirect) {
        radiologyService.report(id, findings, impression);
        redirect.addFlashAttribute("success", "Imaging report saved.");
        return "redirect:/radiology";
    }

    @GetMapping("/pharmacy")
    public String pharmacy(Model model) {
        model.addAttribute("title", "Pharmacy");
        model.addAttribute("nav", "pharmacy");
        model.addAttribute("medicines", medicineRepository.findByActiveTrueOrderByNameAsc());
        model.addAttribute("onHand", medicineRepository.findAll().stream().collect(java.util.stream.Collectors.toMap(
                medicine -> medicine.getId(), pharmacyService::onHand)));
        model.addAttribute("expiring", pharmacyService.expiringSoon());
        model.addAttribute("prescriptions", prescriptionRepository.findByStatusOrderByCreatedAtAsc(
                com.hospital.management.prescription.entity.Prescription.Status.ACTIVE));
        return "pharmacy";
    }

    @PostMapping("/pharmacy/medicines")
    public String addMedicine(@RequestParam String name, @RequestParam String category,
                              @RequestParam(required = false) String genericName, @RequestParam BigDecimal price,
                              @RequestParam int reorder, RedirectAttributes redirect) {
        pharmacyService.addMedicine(name, category, genericName, price, reorder);
        redirect.addFlashAttribute("success", "Medicine added to the catalogue.");
        return "redirect:/pharmacy";
    }

    @PostMapping("/pharmacy/stock")
    public String receive(@RequestParam Long medicineId, @RequestParam String batch,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiry,
                          @RequestParam int quantity, RedirectAttributes redirect) {
        pharmacyService.receiveStock(medicineId, batch, expiry, quantity);
        redirect.addFlashAttribute("success", "Stock received.");
        return "redirect:/pharmacy";
    }

    @PostMapping("/pharmacy/dispense")
    public String dispense(@RequestParam Long prescriptionId, @RequestParam Long medicineId, @RequestParam int quantity,
                           RedirectAttributes redirect) {
        pharmacyService.dispense(prescriptionId, medicineId, quantity);
        redirect.addFlashAttribute("success", "Medicine dispensed and billed.");
        return "redirect:/pharmacy";
    }

    @GetMapping("/beds")
    public String beds(Model model) {
        model.addAttribute("title", "Wards and beds");
        model.addAttribute("nav", "beds");
        model.addAttribute("wards", wardRepository.findAll());
        model.addAttribute("beds", bedRepository.findAll());
        return "beds";
    }

    @GetMapping("/admissions")
    public String admissions(Model model) {
        model.addAttribute("title", "Admissions");
        model.addAttribute("nav", "admissions");
        model.addAttribute("admissions", admissionRepository.findAll());
        model.addAttribute("patients", patientRepository.findAll());
        model.addAttribute("doctors", doctorRepository.findByActiveTrueOrderByDoctorCodeAsc());
        model.addAttribute("beds", bedRepository.findByStatus(com.hospital.management.bed.entity.Bed.Status.AVAILABLE));
        return "admissions";
    }

    @PostMapping("/admissions")
    public String admit(@RequestParam Long patientId, @RequestParam Long doctorId, @RequestParam Long bedId,
                        @RequestParam String diagnosis, RedirectAttributes redirect) {
        Admission admission = admissionService.admit(patientId, doctorId, bedId, diagnosis);
        redirect.addFlashAttribute("success", "Admitted " + admission.getAdmissionCode() + ".");
        return "redirect:/admissions";
    }

    @PostMapping("/admissions/{id}/transfer")
    public String transfer(@PathVariable Long id, @RequestParam Long bedId, RedirectAttributes redirect) {
        admissionService.transfer(id, bedId);
        redirect.addFlashAttribute("success", "Patient transferred.");
        return "redirect:/admissions";
    }

    @PostMapping("/admissions/{id}/discharge")
    public String discharge(@PathVariable Long id, @RequestParam String summary, RedirectAttributes redirect) {
        admissionService.discharge(id, summary);
        redirect.addFlashAttribute("success", "Patient discharged. Bed charges added to the bill.");
        return "redirect:/admissions";
    }

    @GetMapping("/nursing")
    public String nursing(Model model) {
        model.addAttribute("title", "Nursing");
        model.addAttribute("nav", "nursing");
        List<Admission> open = admissionRepository.findByStatusOrderByAdmittedAtDesc(Admission.Status.ADMITTED);
        model.addAttribute("admissions", open);
        if (!open.isEmpty()) {
            model.addAttribute("vitals", vitalSignRepository.findByAdmissionIdOrderByRecordedAtDesc(open.get(0).getId()));
        }
        return "nursing";
    }

    @PostMapping("/nursing/vitals")
    public String vitals(@RequestParam Long admissionId, @RequestParam(required = false) BigDecimal temperature,
                         @RequestParam(required = false) Integer pulse, @RequestParam(required = false) Integer systolic,
                         @RequestParam(required = false) Integer diastolic, @RequestParam(required = false) Integer spo2,
                         @RequestParam(required = false) String notes, RedirectAttributes redirect) {
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> BusinessException.notFound("Admission not found."));
        VitalSign vital = new VitalSign();
        vital.setPatient(admission.getPatient());
        vital.setAdmission(admission);
        vital.setRecordedBy(currentUser.requireUser().getUsername());
        vital.setTemperature(temperature);
        vital.setPulse(pulse);
        vital.setSystolic(systolic);
        vital.setDiastolic(diastolic);
        vital.setSpo2(spo2);
        vital.setNotes(notes);
        vital.setRecordedAt(HospitalClock.now());
        vitalSignRepository.save(vital);
        redirect.addFlashAttribute("success", "Vitals recorded.");
        return "redirect:/nursing";
    }

    @PostMapping("/nursing/notes")
    public String nurseNote(@RequestParam Long admissionId, @RequestParam String note, RedirectAttributes redirect) {
        Admission admission = admissionRepository.findById(admissionId).orElseThrow();
        NursingNote nursingNote = new NursingNote();
        nursingNote.setAdmission(admission);
        nursingNote.setPatient(admission.getPatient());
        nursingNote.setAuthorUsername(currentUser.requireUser().getUsername());
        nursingNote.setNote(note);
        nursingNoteRepository.save(nursingNote);
        redirect.addFlashAttribute("success", "Nursing note saved.");
        return "redirect:/nursing";
    }

    @PostMapping("/nursing/meds")
    public String mar(@RequestParam Long admissionId, @RequestParam String medicineName, @RequestParam String dose,
                      @RequestParam MedicationAdmin.Status status, @RequestParam(required = false) String notes,
                      RedirectAttributes redirect) {
        Admission admission = admissionRepository.findById(admissionId).orElseThrow();
        MedicationAdmin admin = new MedicationAdmin();
        admin.setAdmission(admission);
        admin.setMedicineName(medicineName);
        admin.setDose(dose);
        admin.setStatus(status);
        admin.setNotes(notes);
        admin.setGivenBy(currentUser.requireUser().getUsername());
        admin.setGivenAt(HospitalClock.now());
        medicationAdminRepository.save(admin);
        auditService.record("MEDICATION_ADMIN", "Admission", admission.getAdmissionCode(), medicineName + " " + status);
        redirect.addFlashAttribute("success", "Medication administration recorded.");
        return "redirect:/nursing";
    }

    @GetMapping("/emergency")
    public String emergency(Model model) {
        model.addAttribute("title", "Emergency");
        model.addAttribute("nav", "emergency");
        model.addAttribute("cases", emergencyCaseRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("doctors", doctorRepository.findByActiveTrueOrderByDoctorCodeAsc());
        return "emergency";
    }

    @PostMapping("/emergency")
    public String emergencyCase(@RequestParam String firstName, @RequestParam String lastName, @RequestParam String phone,
                                @RequestParam String gender, @RequestParam EmergencyCase.Severity severity,
                                @RequestParam(required = false) Long doctorId, @RequestParam(required = false) String triage,
                                RedirectAttributes redirect) {
        Patient patient = new Patient();
        patient.setPatientCode(codeGenerator.next("PAT"));
        patient.setFirstName(firstName.trim());
        patient.setLastName(lastName.trim());
        patient.setPhone(phone);
        patient.setGender(gender);
        patient.setStatus(Patient.Status.ACTIVE);
        patient = patientRepository.save(patient);
        EmergencyCase emergencyCase = new EmergencyCase();
        emergencyCase.setCaseCode(codeGenerator.next("EM"));
        emergencyCase.setPatient(patient);
        emergencyCase.setSeverity(severity);
        emergencyCase.setTriageNotes(triage);
        emergencyCase.setStatus(EmergencyCase.Status.OPEN);
        if (doctorId != null) {
            emergencyCase.setDoctor(doctorRepository.findById(doctorId).orElse(null));
        }
        emergencyCaseRepository.save(emergencyCase);
        auditService.record("EMERGENCY_REGISTERED", "EmergencyCase", emergencyCase.getCaseCode(), severity.name());
        redirect.addFlashAttribute("success", "Emergency case " + emergencyCase.getCaseCode() + " opened for " + patient.getPatientCode() + ".");
        return "redirect:/emergency";
    }

    @GetMapping("/theatre")
    public String theatre(Model model) {
        model.addAttribute("title", "Operation theatre");
        model.addAttribute("nav", "theatre");
        model.addAttribute("theatres", theatreRepository.findAll());
        model.addAttribute("surgeries", surgeryRepository.findAllByOrderByScheduledAtDesc());
        model.addAttribute("patients", patientRepository.findAll());
        model.addAttribute("doctors", doctorRepository.findByActiveTrueOrderByDoctorCodeAsc());
        return "theatre";
    }

    @PostMapping("/theatre")
    public String scheduleSurgery(@RequestParam Long patientId, @RequestParam Long theatreId, @RequestParam Long surgeonId,
                                  @RequestParam(required = false) String anaesthetist,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime scheduledAt,
                                  @RequestParam String procedure, @RequestParam(required = false) String preOp,
                                  RedirectAttributes redirect) {
        boolean clash = surgeryRepository.findAll().stream().anyMatch(existing ->
                existing.getTheatre().getId().equals(theatreId)
                        && existing.getStatus() != Surgery.Status.CANCELLED
                        && Math.abs(java.time.Duration.between(existing.getScheduledAt(), scheduledAt).toMinutes()) < 120);
        if (clash) {
            throw BusinessException.conflict("That theatre already has a surgery within two hours of this time.");
        }
        Surgery surgery = new Surgery();
        surgery.setSurgeryCode(codeGenerator.next("SX"));
        surgery.setPatient(patientRepository.findById(patientId).orElseThrow());
        surgery.setTheatre(theatreRepository.findById(theatreId).orElseThrow());
        surgery.setSurgeon(doctorRepository.findById(surgeonId).orElseThrow());
        surgery.setAnaesthetistName(anaesthetist);
        surgery.setScheduledAt(scheduledAt);
        surgery.setProcedureName(procedure);
        surgery.setPreOpNotes(preOp);
        surgery.setStatus(Surgery.Status.SCHEDULED);
        surgeryRepository.save(surgery);
        auditService.record("SURGERY_SCHEDULED", "Surgery", surgery.getSurgeryCode(), procedure);
        redirect.addFlashAttribute("success", "Surgery " + surgery.getSurgeryCode() + " scheduled.");
        return "redirect:/theatre";
    }

    @GetMapping("/finance")
    public String finance(Model model) {
        model.addAttribute("title", "Finance");
        model.addAttribute("nav", "finance");
        model.addAttribute("invoices", invoiceRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("payments", paymentRepository.findTop30ByOrderByCreatedAtDesc());
        model.addAttribute("refunds", refundRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("patients", patientRepository.findAll());
        return "finance";
    }

    @PostMapping("/invoices")
    public String manualInvoice(@RequestParam Long patientId, @RequestParam String category, @RequestParam String description,
                                @RequestParam int quantity, @RequestParam BigDecimal unitPrice, RedirectAttributes redirect) {
        Patient patient = patientRepository.findById(patientId).orElseThrow();
        Invoice invoice = billingService.issueManual(patient, category, description, quantity, unitPrice);
        redirect.addFlashAttribute("success", "Charge added to " + invoice.getInvoiceCode() + ".");
        return "redirect:/invoices/" + invoice.getId();
    }

    @GetMapping("/invoices/{id}")
    public String invoice(@PathVariable Long id, Model model) {
        Invoice invoice = billingService.get(id);
        patientAccess.assertCanView(invoice.getPatient());
        model.addAttribute("title", invoice.getInvoiceCode());
        model.addAttribute("nav", currentUser.hasRole(RoleName.PATIENT) ? "my" : "finance");
        model.addAttribute("invoice", invoice);
        model.addAttribute("payments", paymentRepository.findByInvoiceIdOrderByCreatedAtDesc(id));
        model.addAttribute("balance", billingService.balance(invoice));
        model.addAttribute("providers", insuranceProviderRepository.findAll());
        return "invoice";
    }

    @PostMapping("/invoices/{id}/pay")
    public String pay(@PathVariable Long id) {
        PaymentService.StartedPayment started = paymentService.initiate(id);
        return "redirect:" + started.checkoutUrl();
    }

    @GetMapping("/payments/return")
    public String paymentReturn(@RequestParam String reference, RedirectAttributes redirect) {
        var payment = paymentService.verifyAndApply(reference);
        redirect.addFlashAttribute("success", "Payment " + payment.getPaymentCode() + " is " + payment.getStatus() + ". Status was confirmed with the gateway.");
        return "redirect:/invoices/" + payment.getInvoice().getId();
    }

    @PostMapping("/finance/refunds")
    public String refund(@RequestParam Long paymentId, @RequestParam String reason, RedirectAttributes redirect) {
        paymentService.refund(paymentId, reason);
        redirect.addFlashAttribute("success", "Refund confirmed by the gateway.");
        return "redirect:/finance";
    }

    @PostMapping("/insurance/claims")
    public String claim(@RequestParam Long invoiceId, @RequestParam Long providerId, @RequestParam String policyNumber,
                        @RequestParam BigDecimal amount, RedirectAttributes redirect) {
        Invoice invoice = billingService.get(invoiceId);
        InsuranceProvider provider = insuranceProviderRepository.findById(providerId).orElseThrow();
        InsuranceClaim claim = new InsuranceClaim();
        claim.setClaimCode(codeGenerator.next("CLM"));
        claim.setInvoice(invoice);
        claim.setProvider(provider);
        claim.setPolicyNumber(policyNumber);
        claim.setClaimedAmount(Money.scale(amount));
        claim.setStatus(InsuranceClaim.Status.SUBMITTED);
        insuranceClaimRepository.save(claim);
        billingService.setInsuranceShare(invoice, amount);
        auditService.record("CLAIM_SUBMITTED", "InsuranceClaim", claim.getClaimCode(), policyNumber);
        redirect.addFlashAttribute("success", "Claim " + claim.getClaimCode() + " submitted. Patient share updated.");
        return "redirect:/invoices/" + invoiceId;
    }

    @GetMapping("/inventory")
    public String inventory(Model model) {
        model.addAttribute("title", "Inventory");
        model.addAttribute("nav", "inventory");
        model.addAttribute("items", inventoryItemRepository.findAllByOrderByNameAsc());
        return "inventory";
    }

    @PostMapping("/inventory")
    public String addItem(@RequestParam String sku, @RequestParam String name, @RequestParam String category,
                          @RequestParam int quantity, @RequestParam int reorder, @RequestParam String unit,
                          RedirectAttributes redirect) {
        InventoryItem item = new InventoryItem();
        item.setSku(sku.trim());
        item.setName(name.trim());
        item.setCategory(category.trim());
        item.setQuantity(quantity);
        item.setReorderLevel(reorder);
        item.setUnit(unit);
        inventoryItemRepository.save(item);
        redirect.addFlashAttribute("success", "Item stocked.");
        return "redirect:/inventory";
    }

    @GetMapping("/staff")
    public String staff(Model model) {
        model.addAttribute("title", "Staff");
        model.addAttribute("nav", "staff");
        model.addAttribute("staff", staffRepository.findAllByOrderByEmployeeCodeAsc());
        model.addAttribute("departments", departmentRepository.findAll());
        model.addAttribute("roles", List.of(RoleName.NURSE, RoleName.LAB_TECHNICIAN, RoleName.PHARMACIST,
                RoleName.RECEPTIONIST, RoleName.ACCOUNTANT, RoleName.RADIOLOGIST, RoleName.INVENTORY_MANAGER, RoleName.ADMIN));
        return "staff";
    }

    @PostMapping("/staff")
    public String addStaff(@RequestParam String username, @RequestParam String email, @RequestParam String password,
                           @RequestParam String firstName, @RequestParam String lastName, @RequestParam String phone,
                           @RequestParam RoleName role, @RequestParam(required = false) Long departmentId,
                           @RequestParam String designation, @RequestParam String shift, RedirectAttributes redirect) {
        var department = departmentId == null ? null : departmentRepository.findById(departmentId).orElse(null);
        accounts.createStaff(username, email, password, firstName, lastName, phone, role, department, designation, shift);
        redirect.addFlashAttribute("success", "Staff account created.");
        return "redirect:/staff";
    }

    @GetMapping("/admin/audit")
    public String audit(Model model) {
        model.addAttribute("title", "Audit log");
        model.addAttribute("nav", "audit");
        model.addAttribute("logs", auditLogRepository.findTop50ByOrderByCreatedAtDesc());
        return "audit";
    }

    @GetMapping("/admin/users")
    public String users(Model model) {
        model.addAttribute("title", "Accounts");
        model.addAttribute("nav", "users");
        model.addAttribute("users", userRepository.findAll());
        return "users";
    }

    @PostMapping("/admin/users/{id}/status")
    public String status(@PathVariable Long id, @RequestParam User.Status status, RedirectAttributes redirect) {
        accounts.setStatus(id, status);
        redirect.addFlashAttribute("success", "Account status updated.");
        return "redirect:/admin/users";
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("title", "Reports");
        model.addAttribute("nav", "reports");
        return "reports";
    }

    @GetMapping("/reports/patients.csv")
    public ResponseEntity<byte[]> patientsCsv() {
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.ACCOUNTANT)) {
            throw BusinessException.forbidden("You cannot export the patient register.");
        }
        byte[] body = documentService.patientsCsv(patientRepository.findAll());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=patients.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(body);
    }

    @GetMapping("/prescriptions/{id}.pdf")
    public ResponseEntity<byte[]> prescriptionPdf(@PathVariable Long id) {
        var prescription = prescriptionRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Prescription not found."));
        patientAccess.assertCanView(prescription.getPatient());
        return pdf("prescription-" + prescription.getPrescriptionCode() + ".pdf", documentService.prescription(prescription));
    }

    @GetMapping("/invoices/{id}.pdf")
    public ResponseEntity<byte[]> invoicePdf(@PathVariable Long id) {
        Invoice invoice = billingService.get(id);
        patientAccess.assertCanView(invoice.getPatient());
        return pdf("invoice-" + invoice.getInvoiceCode() + ".pdf",
                documentService.invoice(invoice, paymentRepository.findByInvoiceIdOrderByCreatedAtDesc(id)));
    }

    @GetMapping("/documents/lab/{id}.pdf")
    public ResponseEntity<byte[]> labPdf(@PathVariable Long id) {
        var request = laboratoryService.get(id);
        patientAccess.assertCanView(request.getPatient());
        return pdf("lab-" + request.getRequestCode() + ".pdf",
                documentService.labReport(request, labResultRepository.findByRequestId(id).orElse(null)));
    }

    @GetMapping("/documents/radiology/{id}.pdf")
    public ResponseEntity<byte[]> radiologyPdf(@PathVariable Long id) {
        var request = radiologyRequestRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Imaging request not found."));
        patientAccess.assertCanView(request.getPatient());
        return pdf("imaging-" + request.getRequestCode() + ".pdf",
                documentService.radiology(request, radiologyReportRepository.findByRequestId(id).orElse(null)));
    }

    @GetMapping("/documents/discharge/{id}.pdf")
    public ResponseEntity<byte[]> dischargePdf(@PathVariable Long id) {
        Admission admission = admissionRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Admission not found."));
        patientAccess.assertCanView(admission.getPatient());
        return pdf("discharge-" + admission.getAdmissionCode() + ".pdf", documentService.discharge(admission));
    }

    private ResponseEntity<byte[]> pdf(String name, byte[] body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + name)
                .contentType(MediaType.APPLICATION_PDF)
                .body(body);
    }
}
