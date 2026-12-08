package com.hospital.management.payment.repository;

import com.hospital.management.payment.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findAllByOrderByCreatedAtDesc();
}
