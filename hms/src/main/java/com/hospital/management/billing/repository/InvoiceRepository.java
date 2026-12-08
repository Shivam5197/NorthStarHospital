package com.hospital.management.billing.repository;

import com.hospital.management.billing.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<Invoice> findAllByOrderByCreatedAtDesc();
    List<Invoice> findByStatusInOrderByCreatedAtDesc(List<Invoice.Status> statuses);
}
