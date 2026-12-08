package com.hospital.management.operationtheatre.repository;

import com.hospital.management.operationtheatre.entity.Surgery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SurgeryRepository extends JpaRepository<Surgery, Long> {
    List<Surgery> findAllByOrderByScheduledAtDesc();
}
