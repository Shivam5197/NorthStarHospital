package com.hospital.management.pharmacy.repository;

import com.hospital.management.pharmacy.entity.PharmacyStock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PharmacyStockRepository extends JpaRepository<PharmacyStock, Long> {
    List<PharmacyStock> findByMedicineIdAndQuantityGreaterThanOrderByExpiryDateAsc(Long medicineId, int quantity);
    List<PharmacyStock> findByMedicineId(Long medicineId);
}
