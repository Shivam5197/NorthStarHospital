package com.hospital.management.user.repository;

import com.hospital.management.common.enums.RoleName;
import com.hospital.management.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
