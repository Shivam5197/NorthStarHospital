package com.hospital.management.insurance.repository;

import com.hospital.management.insurance.entity.InsuranceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InsuranceProviderRepository extends JpaRepository<InsuranceProvider, Long> {}
