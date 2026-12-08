package com.hospital.management.pharmacy.service;

import com.hospital.management.billing.service.BillingService;
import com.hospital.management.common.exception.BusinessException;
import com.hospital.management.common.service.AuditService;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.common.util.Money;
import com.hospital.management.notification.service.NotificationService;
import com.hospital.management.pharmacy.entity.Dispensation;
import com.hospital.management.pharmacy.entity.Medicine;
import com.hospital.management.pharmacy.entity.PharmacyStock;
import com.hospital.management.pharmacy.repository.DispensationRepository;
import com.hospital.management.pharmacy.repository.MedicineRepository;
import com.hospital.management.pharmacy.repository.PharmacyStockRepository;
import com.hospital.management.prescription.entity.Prescription;
import com.hospital.management.prescription.repository.PrescriptionRepository;
import com.hospital.management.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PharmacyService {
    private final MedicineRepository medicineRepository;
    private final PharmacyStockRepository stockRepository;
    private final DispensationRepository dispensationRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final BillingService billingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional
    public Medicine addMedicine(String name, String category, String genericName, java.math.BigDecimal price, int reorder) {
        Medicine medicine = new Medicine();
        medicine.setName(name.trim());
        medicine.setCategory(category.trim());
        medicine.setGenericName(genericName);
        medicine.setUnitPrice(Money.scale(price));
        medicine.setReorderLevel(reorder);
        medicine.setActive(true);
        return medicineRepository.save(medicine);
    }

    @Transactional
    public PharmacyStock receiveStock(Long medicineId, String batch, LocalDate expiry, int quantity) {
        if (quantity < 1) {
            throw BusinessException.badRequest("Quantity must be positive.");
        }
        if (expiry == null || !expiry.isAfter(HospitalClock.today())) {
            throw BusinessException.badRequest("Expiry date must be in the future.");
        }
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> BusinessException.notFound("Medicine not found."));
        PharmacyStock stock = new PharmacyStock();
        stock.setMedicine(medicine);
        stock.setBatchNo(batch.trim());
        stock.setExpiryDate(expiry);
        stock.setQuantity(quantity);
        PharmacyStock saved = stockRepository.save(stock);
        auditService.record("STOCK_RECEIVED", "Medicine", medicine.getName(), batch + " x" + quantity);
        return saved;
    }

    public int onHand(Medicine medicine) {
        return stockRepository.findByMedicineId(medicine.getId()).stream()
                .filter(stock -> !stock.getExpiryDate().isBefore(HospitalClock.today()))
                .mapToInt(PharmacyStock::getQuantity)
                .sum();
    }

    public boolean lowStock(Medicine medicine) {
        return onHand(medicine) <= medicine.getReorderLevel();
    }

    @Transactional
    public Dispensation dispense(Long prescriptionId, Long medicineId, int quantity) {
        if (quantity < 1) {
            throw BusinessException.badRequest("Dispense at least one unit.");
        }
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> BusinessException.notFound("Prescription not found."));
        if (prescription.getStatus() == Prescription.Status.CANCELLED) {
            throw BusinessException.badRequest("This prescription is cancelled.");
        }
        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() -> BusinessException.notFound("Medicine not found."));
        int remaining = quantity;
        List<PharmacyStock> batches = stockRepository
                .findByMedicineIdAndQuantityGreaterThanOrderByExpiryDateAsc(medicineId, 0);
        for (PharmacyStock batch : batches) {
            if (batch.getExpiryDate().isBefore(HospitalClock.today())) {
                continue;
            }
            int take = Math.min(remaining, batch.getQuantity());
            batch.setQuantity(batch.getQuantity() - take);
            remaining -= take;
            if (remaining == 0) {
                break;
            }
        }
        if (remaining > 0) {
            throw BusinessException.conflict("Not enough unexpired stock to dispense " + quantity + " of " + medicine.getName() + ".");
        }
        Dispensation dispensation = new Dispensation();
        dispensation.setPrescription(prescription);
        dispensation.setPatient(prescription.getPatient());
        dispensation.setMedicine(medicine);
        dispensation.setQuantity(quantity);
        dispensation.setUnitPrice(medicine.getUnitPrice());
        dispensation.setTotalAmount(Money.multiply(medicine.getUnitPrice(), quantity));
        dispensation.setDispensedBy(currentUser.requireUser().getUsername());
        Dispensation saved = dispensationRepository.save(dispensation);
        prescription.setStatus(Prescription.Status.DISPENSED);
        billingService.addCharge(prescription.getPatient(), null, "PHARMACY",
                medicine.getName(), quantity, medicine.getUnitPrice());
        notificationService.notify(prescription.getPatient().getUser(), "PHARMACY", "Medicine dispensed",
                medicine.getName() + " × " + quantity + " against " + prescription.getPrescriptionCode());
        auditService.record("DISPENSED", "Prescription", prescription.getPrescriptionCode(), medicine.getName());
        return saved;
    }

    public List<PharmacyStock> expiringSoon() {
        LocalDate limit = HospitalClock.today().plusDays(90);
        return stockRepository.findAll().stream()
                .filter(stock -> stock.getQuantity() > 0 && !stock.getExpiryDate().isAfter(limit))
                .sorted(Comparator.comparing(PharmacyStock::getExpiryDate))
                .toList();
    }
}
