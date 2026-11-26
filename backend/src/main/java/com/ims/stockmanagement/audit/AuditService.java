package com.ims.stockmanagement.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.stockmanagement.auth.AppUser;
import com.ims.stockmanagement.auth.AppUserRepository;
import com.ims.stockmanagement.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogRepository auditLogs;
    private final AppUserRepository users;
    private final ObjectMapper objectMapper;

    public AuditService(
            AuditLogRepository auditLogs, AppUserRepository users, ObjectMapper objectMapper) {
        this.auditLogs = auditLogs;
        this.users = users;
        this.objectMapper = objectMapper;
    }

    public void record(String actorUsername, String action, String entityType,
            Object entityId, Object before, Object after) {
        AppUser actor = actorUsername == null
                ? null
                : users.findByUsernameIgnoreCase(actorUsername)
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists."));
        JsonNode beforeJson = before == null ? null : objectMapper.valueToTree(before);
        JsonNode afterJson = after == null ? null : objectMapper.valueToTree(after);
        auditLogs.save(new AuditLog(actor, action, entityType,
                entityId == null ? null : entityId.toString(), beforeJson, afterJson));
    }
}
