package com.hospital.management.config;

import com.hospital.management.admission.entity.Admission;
import com.hospital.management.admission.service.AdmissionService;
import com.hospital.management.appointment.entity.Appointment;
import com.hospital.management.appointment.repository.AppointmentRepository;
import com.hospital.management.appointment.service.AppointmentService;
import com.hospital.management.bed.entity.Bed;
import com.hospital.management.bed.repository.BedRepository;
import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.enums.RoleName;
import com.hospital.management.common.util.CodeGenerator;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.common.util.Money;
import com.hospital.management.department.entity.Department;
import com.hospital.management.department.repository.DepartmentRepository;
import com.hospital.management.doctor.entity.Doctor;
import com.hospital.management.doctor.entity.DoctorSchedule;
import com.hospital.management.doctor.repository.DoctorRepository;
import com.hospital.management.doctor.repository.DoctorScheduleRepository;
import com.hospital.management.insurance.entity.InsuranceProvider;
import com.hospital.management.insurance.repository.InsuranceProviderRepository;
import com.hospital.management.inventory.entity.InventoryItem;
import com.hospital.management.inventory.repository.InventoryItemRepository;
import com.hospital.management.laboratory.entity.LabRequest;
import com.hospital.management.laboratory.entity.LabTest;
import com.hospital.management.laboratory.repository.LabRequestRepository;
import com.hospital.management.laboratory.repository.LabTestRepository;
import com.hospital.management.operationtheatre.entity.OperationTheatre;
import com.hospital.management.operationtheatre.repository.OperationTheatreRepository;
import com.hospital.management.patient.entity.Patient;
import com.hospital.management.patient.repository.PatientRepository;
import com.hospital.management.pharmacy.entity.Medicine;
import com.hospital.management.pharmacy.entity.PharmacyStock;
import com.hospital.management.pharmacy.entity.Supplier;
import com.hospital.management.pharmacy.repository.MedicineRepository;
import com.hospital.management.pharmacy.repository.PharmacyStockRepository;
import com.hospital.management.pharmacy.repository.SupplierRepository;
import com.hospital.management.prescription.entity.Prescription;
import com.hospital.management.prescription.entity.PrescriptionItem;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.staff.entity.Staff;
import com.hospital.management.staff.repository.StaffRepository;
import com.hospital.management.user.entity.Permission;
import com.hospital.management.user.entity.Role;
import com.hospital.management.user.entity.User;
import com.hospital.management.user.repository.PermissionRepository;
import com.hospital.management.user.repository.RoleRepository;
import com.hospital.management.user.repository.UserRepository;
import com.hospital.management.ward.entity.Ward;
import com.hospital.management.ward.repository.WardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    public static final String DEMO_PASSWORD = "Northstar#1";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final PatientRepository patientRepository;
    private final StaffRepository staffRepository;
    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final LabTestRepository labTestRepository;
    private final LabRequestRepository labRequestRepository;
    private final MedicineRepository medicineRepository;
    private final PharmacyStockRepository stockRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryItemRepository inventoryRepository;
    private final InsuranceProviderRepository insuranceProviderRepository;
    private final OperationTheatreRepository theatreRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AdmissionService admissionService;
    private final BillingService billingService;
    private final CodeGenerator codeGenerator;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        Map<RoleName, Role> roles = seedRoles();
        Department medicine = department("General Medicine", "Adult outpatient and inpatient medicine", "Dr. Ananya Sharma");
        Department cardio = department("Cardiology", "Heart and vascular care", "Dr. Rohan Mehta");
        Department ortho = department("Orthopaedics", "Bones, joints and trauma", "Dr. Kavita Iyer");
        department("Paediatrics", "Care for infants and children", "Dr. Neel Joshi");
        department("Obstetrics & Gynaecology", "Women's health and maternity", "Dr. Farah Khan");
        department("Emergency", "24-hour emergency and triage", "Dr. Ananya Sharma");

        User ananyaUser = user("dr.sharma", "ananya.sharma@northstar.hospital", "Ananya", "Sharma", "9810001001", roles.get(RoleName.DOCTOR));
        User rohanUser = user("dr.mehta", "rohan.mehta@northstar.hospital", "Rohan", "Mehta", "9810001002", roles.get(RoleName.DOCTOR));
        User kavitaUser = user("dr.iyer", "kavita.iyer@northstar.hospital", "Kavita", "Iyer", "9810001003", roles.get(RoleName.DOCTOR));
        Doctor ananya = doctor(ananyaUser, medicine, "General Physician", "MBBS, MD", 11, "800");
        Doctor rohan = doctor(rohanUser, cardio, "Cardiologist", "MBBS, DM Cardiology", 14, "1500");
        Doctor kavita = doctor(kavitaUser, ortho, "Orthopaedic Surgeon", "MBBS, MS Ortho", 9, "1200");

        user("superadmin", "superadmin@northstar.hospital", "Asha", "Malik", "9810000001", roles.get(RoleName.SUPER_ADMIN));
        user("admin", "admin@northstar.hospital", "Vikram", "Sethi", "9810000002", roles.get(RoleName.ADMIN));
        User reception = user("reception", "reception@northstar.hospital", "Pooja", "Nair", "9810000003", roles.get(RoleName.RECEPTIONIST));
        User lab = user("lab", "lab@northstar.hospital", "Imran", "Qureshi", "9810000004", roles.get(RoleName.LAB_TECHNICIAN));
        User pharmacy = user("pharmacy", "pharmacy@northstar.hospital", "Suresh", "Patel", "9810000005", roles.get(RoleName.PHARMACIST));
        User nurse = user("nurse", "nurse@northstar.hospital", "Lata", "Devi", "9810000006", roles.get(RoleName.NURSE));
        user("accounts", "accounts@northstar.hospital", "Nikhil", "Bansal", "9810000007", roles.get(RoleName.ACCOUNTANT));
        user("radio", "radio@northstar.hospital", "Meera", "Das", "9810000008", roles.get(RoleName.RADIOLOGIST));
        User stores = user("stores", "stores@northstar.hospital", "Harish", "Gupta", "9810000009", roles.get(RoleName.INVENTORY_MANAGER));

        staff(reception, medicine, "Front office lead", "Morning");
        staff(lab, medicine, "Senior lab technician", "Morning");
        staff(pharmacy, medicine, "Pharmacist", "Morning");
        staff(nurse, medicine, "Ward nurse", "Morning");
        staff(stores, medicine, "Stores in-charge", "General");

        Patient anita = patient("patient.anita", "anita.kapoor@example.com", "Anita", "Kapoor", "Female",
                LocalDate.of(1994, 4, 12), "B+", "9876500101", "Model Town, Sonipat",
                "Penicillin", "Seasonal asthma", "None", "Raj Kapoor", "9876500191");
        Patient imran = patient("patient.imran", "imran.khan@example.com", "Imran", "Khan", "Male",
                LocalDate.of(1986, 11, 2), "O+", "9876500102", "Sector 14, Sonipat",
                "None known", "Hypertension", "Hypertension", "Shabana Khan", "9876500192");
        Patient sneha = patient("patient.sneha", "sneha.yadav@example.com", "Sneha", "Yadav", "Female",
                LocalDate.of(1999, 1, 28), "A+", "9876500103", "Murthal Road, Sonipat",
                "Sulfa drugs", "None significant", "None", "Amit Yadav", "9876500193");

        Ward general = ward("General Ward A", Ward.Type.GENERAL, "1", "1500");
        Ward privateWard = ward("Private Rooms", Ward.Type.PRIVATE, "2", "4500");
        Ward icu = ward("ICU", Ward.Type.ICU, "3", "9000");
        Ward emergency = ward("Emergency Bays", Ward.Type.EMERGENCY, "G", "2000");
        beds(general, "A", 6);
        beds(privateWard, "P", 3);
        beds(icu, "I", 3);
        beds(emergency, "E", 4);

        LabTest cbc = lab("CBC", "Complete blood count", "Haematology", "450", "10^3/uL", "4.5-11");
        lab("LFT", "Liver function test", "Biochemistry", "900", "", "See panel");
        lab("KFT", "Kidney function test", "Biochemistry", "850", "", "See panel");
        lab("LIPID", "Lipid profile", "Biochemistry", "700", "mg/dL", "LDL < 100");
        lab("TSH", "Thyroid stimulating hormone", "Endocrine", "500", "uIU/mL", "0.4-4.0");
        lab("HBA1C", "HbA1c", "Diabetes", "600", "%", "4.0-5.6");
        lab("URINE", "Urine routine", "Clinical pathology", "250", "", "Negative");

        Medicine para = medicine("Paracetamol 500mg", "Analgesic", "Paracetamol", "12", 40);
        Medicine amlo = medicine("Amlodipine 5mg", "Cardiac", "Amlodipine", "8", 30);
        medicine("Amoxicillin 500mg", "Antibiotic", "Amoxicillin", "18", 20);
        stock(para, "B2401", LocalDate.now().plusMonths(14), 200);
        stock(amlo, "B1188", LocalDate.now().plusDays(40), 12);
        stock(amlo, "B2201", LocalDate.now().plusMonths(8), 4);

        Supplier supplier = new Supplier();
        supplier.setName("Aarogya Pharma Distributors");
        supplier.setPhone("01140001122");
        supplier.setEmail("orders@aarogyapharma.example");
        supplier.setAddress("Narela, Delhi");
        supplierRepository.save(supplier);

        item("GLV-M", "Nitrile gloves (box)", "CONSUMABLE", 18, 20, "box");
        item("SYR-10", "10 ml syringe", "SURGICAL", 80, 50, "piece");
        item("ECG-LEAD", "ECG lead set", "EQUIPMENT", 4, 2, "set");
        item("CULT-MED", "Culture media plates", "LAB", 6, 10, "pack");

        InsuranceProvider star = new InsuranceProvider();
        star.setName("Star Health");
        star.setPhone("1800-111-222");
        star.setEmail("claims@starhealth.example");
        insuranceProviderRepository.save(star);

        theatre("OT-1");
        theatre("OT-2");

        LocalDateTime slot = LocalDateTime.of(HospitalClock.today(), LocalTime.of(16, 30));
        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(codeGenerator.next("APT"));
        appointment.setPatient(anita);
        appointment.setDoctor(ananya);
        appointment.setAppointmentDateTime(slot);
        appointment.setReason("Follow-up for seasonal asthma");
        appointment.setStatus(Appointment.Status.SCHEDULED);
        appointment.setSlotKey(AppointmentService.slotKey(ananya.getId(), slot));
        appointmentRepository.save(appointment);

        Prescription rx = new Prescription();
        rx.setPrescriptionCode(codeGenerator.next("RX"));
        rx.setPatient(imran);
        rx.setDoctor(rohan);
        rx.setNotes("Continue blood pressure review in 2 weeks.");
        rx.setStatus(Prescription.Status.ACTIVE);
        PrescriptionItem item = new PrescriptionItem();
        item.setPrescription(rx);
        item.setMedicineName("Amlodipine 5mg");
        item.setDosage("5 mg");
        item.setFrequency("Once daily");
        item.setDurationDays(30);
        item.setInstructions("Take in the morning");
        rx.getItems().add(item);
        prescriptionRepository.save(rx);

        LabRequest request = new LabRequest();
        request.setRequestCode(codeGenerator.next("LAB"));
        request.setPatient(anita);
        request.setDoctor(ananya);
        request.setTest(cbc);
        request.setClinicalNotes("Baseline counts before review");
        request.setStatus(LabRequest.Status.REQUESTED);
        labRequestRepository.save(request);

        Bed icuBed = bedRepository.findByWardIdOrderByBedNumberAsc(icu.getId()).get(0);
        admissionService.admit(sneha.getId(), kavita.getId(), icuBed.getId(), "Post-trauma observation after road accident");

        billingService.addCharge(anita, null, "CONSULTATION", "Registration and consultation estimate", 1, Money.of("800"));
    }

    private Map<RoleName, Role> seedRoles() {
        Map<RoleName, Role> roles = new EnumMap<>(RoleName.class);
        for (RoleName name : RoleName.values()) {
            Role role = new Role();
            role.setName(name);
            role.setDescription(name.name().replace('_', ' ').toLowerCase());
            roles.put(name, roleRepository.save(role));
        }
        String[] codes = {"PATIENT_READ", "PATIENT_WRITE", "BILLING_WRITE", "REFUND", "USER_ADMIN", "CLINICAL_WRITE", "STOCK_WRITE"};
        for (String code : codes) {
            Permission permission = new Permission();
            permission.setCode(code);
            permission.setDescription(code.replace('_', ' ').toLowerCase());
            permissionRepository.save(permission);
        }
        return roles;
    }

    private Department department(String name, String description, String head) {
        Department department = new Department();
        department.setName(name);
        department.setDescription(description);
        department.setHeadName(head);
        department.setActive(true);
        return departmentRepository.save(department);
    }

    private User user(String username, String email, String first, String last, String phone, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setFirstName(first);
        user.setLastName(last);
        user.setPhone(phone);
        user.setStatus(User.Status.ACTIVE);
        user.setRoles(Set.of(role));
        return userRepository.save(user);
    }

    private Doctor doctor(User user, Department department, String specialization, String qualifications, int years, String fee) {
        Doctor doctor = new Doctor();
        doctor.setDoctorCode(codeGenerator.next("DOC"));
        doctor.setUser(user);
        doctor.setDepartment(department);
        doctor.setSpecialization(specialization);
        doctor.setQualifications(qualifications);
        doctor.setExperienceYears(years);
        doctor.setConsultationFee(new BigDecimal(fee));
        doctor.setActive(true);
        Doctor saved = doctorRepository.save(doctor);
        for (int day = 1; day <= 6; day++) {
            DoctorSchedule schedule = new DoctorSchedule();
            schedule.setDoctor(saved);
            schedule.setDayOfWeek(day);
            schedule.setStartTime(LocalTime.of(9, 0));
            schedule.setEndTime(LocalTime.of(17, 0));
            schedule.setSlotMinutes(30);
            scheduleRepository.save(schedule);
        }
        return saved;
    }

    private void staff(User user, Department department, String designation, String shift) {
        Staff staff = new Staff();
        staff.setEmployeeCode(codeGenerator.next("STF"));
        staff.setUser(user);
        staff.setDepartment(department);
        staff.setDesignation(designation);
        staff.setShiftName(shift);
        staff.setActive(true);
        staffRepository.save(staff);
    }

    private Patient patient(String username, String email, String first, String last, String gender, LocalDate dob,
                            String blood, String phone, String address, String allergies, String history,
                            String conditions, String emergencyName, String emergencyPhone) {
        User account = user(username, email, first, last, phone, roleRepository.findByName(RoleName.PATIENT).orElseThrow());
        Patient patient = new Patient();
        patient.setPatientCode(codeGenerator.next("PAT"));
        patient.setUser(account);
        patient.setFirstName(first);
        patient.setLastName(last);
        patient.setGender(gender);
        patient.setDateOfBirth(dob);
        patient.setBloodGroup(blood);
        patient.setPhone(phone);
        patient.setEmail(email);
        patient.setAddress(address);
        patient.setAllergies(allergies);
        patient.setMedicalHistory(history);
        patient.setExistingConditions(conditions);
        patient.setEmergencyContactName(emergencyName);
        patient.setEmergencyContactPhone(emergencyPhone);
        patient.setStatus(Patient.Status.ACTIVE);
        return patientRepository.save(patient);
    }

    private Ward ward(String name, Ward.Type type, String floor, String rate) {
        Ward ward = new Ward();
        ward.setName(name);
        ward.setWardType(type);
        ward.setFloorLabel(floor);
        ward.setDailyRate(Money.of(rate));
        return wardRepository.save(ward);
    }

    private void beds(Ward ward, String prefix, int count) {
        for (int i = 1; i <= count; i++) {
            Bed bed = new Bed();
            bed.setWard(ward);
            bed.setBedNumber(prefix + i);
            bed.setStatus(Bed.Status.AVAILABLE);
            bedRepository.save(bed);
        }
    }

    private LabTest lab(String code, String name, String category, String price, String unit, String range) {
        LabTest test = new LabTest();
        test.setCode(code);
        test.setName(name);
        test.setCategory(category);
        test.setPrice(Money.of(price));
        test.setUnit(unit);
        test.setReferenceRange(range);
        test.setActive(true);
        return labTestRepository.save(test);
    }

    private Medicine medicine(String name, String category, String generic, String price, int reorder) {
        Medicine medicine = new Medicine();
        medicine.setName(name);
        medicine.setCategory(category);
        medicine.setGenericName(generic);
        medicine.setUnitPrice(Money.of(price));
        medicine.setReorderLevel(reorder);
        medicine.setActive(true);
        return medicineRepository.save(medicine);
    }

    private void stock(Medicine medicine, String batch, LocalDate expiry, int qty) {
        PharmacyStock stock = new PharmacyStock();
        stock.setMedicine(medicine);
        stock.setBatchNo(batch);
        stock.setExpiryDate(expiry);
        stock.setQuantity(qty);
        stockRepository.save(stock);
    }

    private void item(String sku, String name, String category, int qty, int reorder, String unit) {
        InventoryItem item = new InventoryItem();
        item.setSku(sku);
        item.setName(name);
        item.setCategory(category);
        item.setQuantity(qty);
        item.setReorderLevel(reorder);
        item.setUnit(unit);
        inventoryRepository.save(item);
    }

    private void theatre(String name) {
        OperationTheatre theatre = new OperationTheatre();
        theatre.setName(name);
        theatre.setStatus(OperationTheatre.Status.AVAILABLE);
        theatreRepository.save(theatre);
    }
}
