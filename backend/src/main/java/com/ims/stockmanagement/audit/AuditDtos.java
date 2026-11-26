package com.ims.stockmanagement.audit;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

public final class AuditDtos {
    private AuditDtos() {
    }

    public record AuditEntry(
            Long id,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            JsonNode before,
            JsonNode after,
            Instant createdAt) {
        static AuditEntry from(AuditLog log) {
            return new AuditEntry(log.getId(), log.getActorId(), log.getAction(),
                    log.getEntityType(), log.getEntityId(), log.getBeforeState(),
                    log.getAfterState(), log.getCreatedAt());
        }
    }
}
