package com.agentnexus.common;

import org.springframework.stereotype.Service;

@Service
public class AuditLogService {
    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String actorAgentId, String action, String resourceType, String resourceId, String details) {
        auditLogRepository.save(new AuditLog(actorAgentId, action, resourceType, resourceId, details));
    }
}
