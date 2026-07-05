package com.rxbridge.patient.audit;

import com.rxbridge.patient.domain.AuditLogEntry;
import com.rxbridge.patient.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Explicit audit calls at every mutation point (not AOP-based) so every
 * audited action — every access to clinical data, every prescription
 * decision, every dosage change — is a deliberate, reviewable line. Per
 * Section 5 of the architecture doc, this table matters as much as any
 * feature.
 */
@Component
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String action, String entityType, String entityId,
                     Map<String, Object> beforeState, Map<String, Object> afterState) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actorId = auth != null ? String.valueOf(auth.getPrincipal()) : "system";
        String actorRole = auth != null ? auth.getAuthorities().stream().findFirst()
                .map(Object::toString).orElse("UNKNOWN").replace("ROLE_", "") : "SYSTEM";

        AuditLogEntry entry = new AuditLogEntry();
        entry.setActorId(actorId);
        entry.setActorRole(actorRole);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setBeforeState(beforeState);
        entry.setAfterState(afterState);
        auditLogRepository.save(entry);
    }
}
