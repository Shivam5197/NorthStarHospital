package com.hospital.management.bed.repository;

import com.hospital.management.bed.entity.Bed;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByWardIdOrderByBedNumberAsc(Long wardId);
    List<Bed> findByStatus(Bed.Status status);
    long countByStatus(Bed.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bed b where b.id = :id")
    Optional<Bed> lockById(@Param("id") Long id);
}
