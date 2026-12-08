package com.hospital.management.common.service;

import com.hospital.management.common.entity.AuditLog;
import com.hospital.management.common.repository.AuditLogRepository;
import com.hospital.management.common.util.HospitalClock;
import com.hospital.management.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public void record(String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setCreatedAt(HospitalClock.now());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() != null) {
            log.setActorUsername(authentication.getName());
        } else {
            log.setActorUsername("system");
        }
        auditLogRepository.save(log);
    }

    public void record(User actor, String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActorUsername(actor == null ? "system" : actor.getUsername());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setCreatedAt(HospitalClock.now());
        auditLogRepository.save(log);
    }
}
