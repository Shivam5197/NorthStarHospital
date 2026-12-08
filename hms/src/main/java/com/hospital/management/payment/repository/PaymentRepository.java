package com.hospital.management.payment.repository;

import com.hospital.management.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByGatewayReference(String gatewayReference);
    Optional<Payment> findFirstByInvoiceIdAndStatusOrderByCreatedAtDesc(Long invoiceId, Payment.Status status);
    List<Payment> findByInvoiceIdOrderByCreatedAtDesc(Long invoiceId);
    List<Payment> findTop30ByOrderByCreatedAtDesc();
    List<Payment> findByStatus(Payment.Status status);
}
