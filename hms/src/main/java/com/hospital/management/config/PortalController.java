package com.hospital.management.config;

import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.appointment.service.AppointmentService;
import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.dashboard.DashboardService;
import com.hospital.management.department.entity.Department;
import com.hospital.management.department.repository.DepartmentRepository;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.admission.repository.AdmissionRepository;
import com.hospital.management.billing.repository.InvoiceRepository;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabTestRepository;
import com.hospital.management.radiology.repository.RadiologyRequestRepository;
import com.hospital.management.medicalrecord.repository.DiagnosisRepository;
import com.hospital.management.medicalrecord.repository.MedicalRecordRepository;
import com.hospital.management.medicalrecord.service.ClinicalService;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.patient.service.PatientAccess;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.radiology.entity.RadiologyRequest;
import com.hospital.management.security.CurrentUser;
import com.hospital.management.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

@Controller
@RequiredArgsConstructor
public class PortalController {
    private final UserAccountService accounts;
    private final CurrentUser currentUser;
    private final DashboardService dashboardService;
    private final PatientRepository patientRepository;
    private final PatientAccess patientAccess;
    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentService appointmentService;
    private final ClinicalService clinicalService;
    private final MedicalRecordRepository medicalRecordRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final LabTestRepository labTestRepository;
    private final LabRequestRepository labRequestRepository;
    private final RadiologyRequestRepository radiologyRequestRepository;
    private final InvoiceRepository invoiceRepository;
    private final AdmissionRepository admissionRepository;
    private final NotificationService notificationService;

    @GetMapping("/")
    public String landing() {
        return "landing";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String email, @RequestParam String password,
                           @RequestParam String firstName, @RequestParam String lastName, @RequestParam String phone,
                           @RequestParam String gender,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
                           @RequestParam(required = false) String bloodGroup,
                           @RequestParam(required = false) String address,
                           @RequestParam(required = false) String allergies,
                           @RequestParam(required = false) String medicalHistory,
                           @RequestParam(required = false) String existingConditions,
                           @RequestParam(required = false) String emergencyContactName,
                           @RequestParam(required = false) String emergencyContactPhone,
                           RedirectAttributes redirect) {
        Patient patient = accounts.registerPatient(username, email, password, firstName, lastName, phone, gender,
                dateOfBirth, bloodGroup, address, allergies, medicalHistory, existingConditions,
                emergencyContactName, emergencyContactPhone);
        redirect.addFlashAttribute("success", "Registered. Your patient ID is " + patient.getPatientCode() + ". Sign in to continue.");
        return "redirect:/login";
    }

    @GetMapping("/forgot-password")
    public String forgotForm() {
        return "forgot";
    }

    @PostMapping("/forgot-password")
    public String forgot(@RequestParam String username, Model model) {
        String token = accounts.startReset(username);
        model.addAttribute("sent", true);
        model.addAttribute("token", token);
        model.addAttribute("username", username);
        return "forgot";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam(required = false) String token, Model model) {
        model.addAttribute("token", token);
        return "reset";
    }

    @PostMapping("/reset-password")
    public String reset(@RequestParam String token, @RequestParam String password, RedirectAttributes redirect) {
        accounts.resetPassword(token, password);
        redirect.addFlashAttribute("success", "Password updated. You can sign in.");
        return "redirect:/login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("nav", "dashboard");
        model.addAttribute("stats", dashboardService.stats());
        model.addAttribute("today", dashboardService.todayAppointments());
        model.addAttribute("departments", dashboardService.departments());
        model.addAttribute("doctorLoad", dashboardService.doctorLoad());
        if (currentUser.hasRole(RoleName.DOCTOR)) {
            model.addAttribute("mine", appointmentRepository.findByDoctorIdOrderByAppointmentDateTimeDesc(
                    currentUser.requireDoctor().getId()));
        }
        if (currentUser.hasRole(RoleName.PATIENT)) {
            Patient patient = currentUser.requirePatient();
            model.addAttribute("patient", patient);
            model.addAttribute("upcoming", appointmentRepository.findByPatientIdOrderByAppointmentDateTimeDesc(patient.getId()));
        }
        model.addAttribute("title", "Dashboard");
        return "dashboard";
    }

    @GetMapping("/patients")
    public String patients(@RequestParam(required = false) String q, Model model) {
        if (currentUser.hasRole(RoleName.PATIENT) && !wideStaff()) {
            return "redirect:/my";
        }
        model.addAttribute("nav", "patients");
        model.addAttribute("title", "Patients");
        if (currentUser.hasRole(RoleName.DOCTOR) && !currentUser.hasAny(
                RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.NURSE)) {
            var mine = new java.util.LinkedHashMap<Long, Patient>();
            String needle = q == null ? "" : q.trim().toLowerCase();
            for (var appointment : appointmentRepository.findByDoctorIdOrderByAppointmentDateTimeDesc(
                    currentUser.requireDoctor().getId())) {
                Patient patient = appointment.getPatient();
                if (needle.isEmpty()
                        || patient.fullName().toLowerCase().contains(needle)
                        || patient.getPatientCode().toLowerCase().contains(needle)) {
                    mine.putIfAbsent(patient.getId(), patient);
                }
            }
            model.addAttribute("patients", new java.util.ArrayList<>(mine.values()));
        } else {
            model.addAttribute("patients", (q == null || q.isBlank()) ? patientRepository.findAll() : patientRepository.search(q.trim()));
        }
        model.addAttribute("q", q);
        return "patients";
    }

    @GetMapping("/patients/new")
    public String newPatient(Model model) {
        model.addAttribute("title", "Register patient");
        model.addAttribute("nav", "patients");
        return "patient-form";
    }

    @PostMapping("/patients")
    public String createPatient(@RequestParam String username, @RequestParam String email, @RequestParam String password,
                                @RequestParam String firstName, @RequestParam String lastName, @RequestParam String phone,
                                @RequestParam String gender,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
                                @RequestParam(required = false) String bloodGroup,
                                @RequestParam(required = false) String address,
                                @RequestParam(required = false) String allergies,
                                @RequestParam(required = false) String medicalHistory,
                                @RequestParam(required = false) String existingConditions,
                                @RequestParam(required = false) String emergencyContactName,
                                @RequestParam(required = false) String emergencyContactPhone,
                                RedirectAttributes redirect) {
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST)) {
            throw BusinessException.forbidden("Only reception or admin can register a patient from the desk.");
        }
        Patient patient = accounts.registerPatient(username, email, password, firstName, lastName, phone, gender,
                dateOfBirth, bloodGroup, address, allergies, medicalHistory, existingConditions,
                emergencyContactName, emergencyContactPhone);
        redirect.addFlashAttribute("success", "Patient " + patient.getPatientCode() + " created.");
        return "redirect:/patients/" + patient.getId();
    }

    @GetMapping("/patients/{id}")
    public String patient(@PathVariable Long id, Model model) {
        Patient patient = patientRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Patient not found."));
        patientAccess.assertCanView(patient);
        model.addAttribute("title", patient.fullName());
        model.addAttribute("nav", "patients");
        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointmentRepository.findByPatientIdOrderByAppointmentDateTimeDesc(id));
        model.addAttribute("records", medicalRecordRepository.findByPatientIdOrderByCreatedAtDesc(id));
        model.addAttribute("diagnoses", diagnosisRepository.findByPatientIdOrderByCreatedAtDesc(id));
        model.addAttribute("prescriptions", prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(id));
        return "patient";
    }

    @GetMapping("/doctors")
    public String doctors(Model model) {
        model.addAttribute("title", "Doctors");
        model.addAttribute("nav", "doctors");
        model.addAttribute("doctors", doctorRepository.findAll());
        return "doctors";
    }

    @GetMapping("/doctors/new")
    public String newDoctor(Model model) {
        model.addAttribute("title", "Add doctor");
        model.addAttribute("nav", "doctors");
        model.addAttribute("departments", departmentRepository.findAll());
        return "doctor-form";
    }

    @PostMapping("/doctors")
    public String createDoctor(@RequestParam String username, @RequestParam String email, @RequestParam String password,
                               @RequestParam String firstName, @RequestParam String lastName, @RequestParam String phone,
                               @RequestParam Long departmentId, @RequestParam String specialization,
                               @RequestParam String qualifications, @RequestParam int experienceYears,
                               @RequestParam BigDecimal consultationFee, RedirectAttributes redirect) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> BusinessException.notFound("Department not found."));
        var doctor = accounts.createDoctor(username, email, password, firstName, lastName, phone, department,
                specialization, qualifications, experienceYears, consultationFee);
        redirect.addFlashAttribute("success", "Doctor " + doctor.getDoctorCode() + " added. Monday–Saturday, 09:00–17:00.");
        return "redirect:/doctors";
    }

    @GetMapping("/departments")
    public String departments(Model model) {
        model.addAttribute("title", "Departments");
        model.addAttribute("nav", "departments");
        model.addAttribute("departments", departmentRepository.findAll());
        model.addAttribute("stats", dashboardService.departments());
        return "departments";
    }

    @PostMapping("/departments")
    public String addDepartment(@RequestParam String name, @RequestParam(required = false) String description,
                                @RequestParam(required = false) String headName, RedirectAttributes redirect) {
        if (!currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN)) {
            throw BusinessException.forbidden("Only an admin can add a department.");
        }
        Department department = new Department();
        department.setName(name.trim());
        department.setDescription(description);
        department.setHeadName(headName);
        department.setActive(true);
        departmentRepository.save(department);
        redirect.addFlashAttribute("success", "Department added.");
        return "redirect:/departments";
    }

    @GetMapping("/appointments")
    public String appointments(Model model) {
        model.addAttribute("title", "Appointments");
        model.addAttribute("nav", "appointments");
        if (currentUser.hasRole(RoleName.PATIENT)) {
            model.addAttribute("appointments", appointmentRepository.findByPatientIdOrderByAppointmentDateTimeDesc(
                    currentUser.requirePatient().getId()));
        } else if (currentUser.hasRole(RoleName.DOCTOR) && !currentUser.hasAny(RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.SUPER_ADMIN)) {
            model.addAttribute("appointments", appointmentRepository.findByDoctorIdOrderByAppointmentDateTimeDesc(
                    currentUser.requireDoctor().getId()));
        } else {
            model.addAttribute("appointments", appointmentRepository.findAll());
        }
        return "appointments";
    }

    @GetMapping("/appointments/book")
    public String bookForm(@RequestParam(required = false) Long doctorId,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           Model model) {
        model.addAttribute("title", "Book appointment");
        model.addAttribute("nav", "appointments");
        model.addAttribute("doctors", doctorRepository.findByActiveTrueOrderByDoctorCodeAsc());
        model.addAttribute("patients", currentUser.hasRole(RoleName.PATIENT) ? java.util.List.of(currentUser.requirePatient()) : patientRepository.findAll());
        LocalDate day = date == null ? com.hospital.management.common.util.HospitalClock.today() : date;
        model.addAttribute("date", day);
        model.addAttribute("doctorId", doctorId);
        if (doctorId != null) {
            model.addAttribute("slots", appointmentService.openSlots(doctorId, day));
        }
        return "book";
    }

    @PostMapping("/appointments")
    public String book(@RequestParam Long patientId, @RequestParam Long doctorId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime slot,
                       @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        Appointment appointment = appointmentService.book(patientId, doctorId, slot, reason);
        redirect.addFlashAttribute("success", "Booked " + appointment.getAppointmentCode() + ".");
        return "redirect:/appointments";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        appointmentService.cancel(id);
        redirect.addFlashAttribute("success", "Appointment cancelled.");
        return "redirect:/appointments";
    }

    @PostMapping("/appointments/{id}/check-in")
    public String checkIn(@PathVariable Long id, RedirectAttributes redirect) {
        appointmentService.checkIn(id);
        redirect.addFlashAttribute("success", "Patient checked in.");
        return "redirect:/appointments";
    }

    @GetMapping("/consult/{id}")
    public String consult(@PathVariable Long id, Model model) {
        Appointment appointment = appointmentService.get(id);
        model.addAttribute("title", "Consultation");
        model.addAttribute("nav", "appointments");
        model.addAttribute("appointment", appointment);
        model.addAttribute("records", medicalRecordRepository.findByPatientIdOrderByCreatedAtDesc(appointment.getPatient().getId()));
        model.addAttribute("prescriptions", prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(appointment.getPatient().getId()));
        model.addAttribute("tests", labTestRepository.findByActiveTrueOrderByCategoryAscNameAsc());
        model.addAttribute("modalities", RadiologyRequest.Modality.values());
        return "consult";
    }

    @PostMapping("/consult/{id}/note")
    public String note(@PathVariable Long id, @RequestParam String complaint, @RequestParam String notes,
                       @RequestParam String diagnosis, @RequestParam String plan, RedirectAttributes redirect) {
        Appointment appointment = appointmentService.get(id);
        clinicalService.recordConsultation(appointment.getPatient().getId(), id, complaint, notes, diagnosis, plan);
        redirect.addFlashAttribute("success", "Clinical note saved.");
        return "redirect:/consult/" + id;
    }

    @PostMapping("/consult/{id}/rx")
    public String rx(@PathVariable Long id, @RequestParam String medicine, @RequestParam String dosage,
                     @RequestParam String frequency, @RequestParam int days,
                     @RequestParam(required = false) String instructions, RedirectAttributes redirect) {
        Appointment appointment = appointmentService.get(id);
        clinicalService.prescribe(appointment.getPatient().getId(), null, null, medicine, dosage, frequency, days, instructions);
        redirect.addFlashAttribute("success", "Prescription written.");
        return "redirect:/consult/" + id;
    }

    @PostMapping("/consult/{id}/lab")
    public String orderLab(@PathVariable Long id, @RequestParam Long testId,
                           @RequestParam(required = false) String notes, RedirectAttributes redirect) {
        Appointment appointment = appointmentService.get(id);
        clinicalService.requestLab(appointment.getPatient().getId(), testId, notes);
        redirect.addFlashAttribute("success", "Laboratory test requested.");
        return "redirect:/consult/" + id;
    }

    @PostMapping("/consult/{id}/imaging")
    public String imaging(@PathVariable Long id, @RequestParam RadiologyRequest.Modality modality,
                          @RequestParam String bodyPart, @RequestParam(required = false) String notes,
                          RedirectAttributes redirect) {
        Appointment appointment = appointmentService.get(id);
        clinicalService.requestImaging(appointment.getPatient().getId(), modality, bodyPart, notes);
        redirect.addFlashAttribute("success", "Imaging requested.");
        return "redirect:/consult/" + id;
    }

    @PostMapping("/consult/{id}/complete")
    public String complete(@PathVariable Long id, RedirectAttributes redirect) {
        appointmentService.complete(id);
        redirect.addFlashAttribute("success", "Consultation completed and consultation fee billed.");
        return "redirect:/consult/" + id;
    }

    @GetMapping("/notifications")
    public String notifications(Model model) {
        var user = currentUser.requireUser();
        model.addAttribute("title", "Notifications");
        model.addAttribute("nav", "notifications");
        model.addAttribute("notes", notificationService.latest(user));
        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String read(@PathVariable Long id) {
        notificationService.markRead(id, currentUser.requireUser());
        return "redirect:/notifications";
    }

    @GetMapping("/my")
    public String my(Model model) {
        Patient patient = currentUser.requirePatient();
        model.addAttribute("title", "My care");
        model.addAttribute("nav", "my");
        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointmentRepository.findByPatientIdOrderByAppointmentDateTimeDesc(patient.getId()));
        model.addAttribute("records", medicalRecordRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId()));
        model.addAttribute("prescriptions", prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId()));
        model.addAttribute("labs", labRequestRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId()));
        model.addAttribute("imaging", radiologyRequestRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId()));
        model.addAttribute("invoices", invoiceRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId()));
        model.addAttribute("admissions", admissionRepository.findByPatientIdOrderByAdmittedAtDesc(patient.getId()));
        return "my";
    }

    private boolean wideStaff() {
        return currentUser.hasAny(RoleName.SUPER_ADMIN, RoleName.ADMIN, RoleName.RECEPTIONIST,
                RoleName.NURSE, RoleName.LAB_TECHNICIAN, RoleName.PHARMACIST, RoleName.ACCOUNTANT,
                RoleName.RADIOLOGIST, RoleName.INVENTORY_MANAGER);
    }
}
