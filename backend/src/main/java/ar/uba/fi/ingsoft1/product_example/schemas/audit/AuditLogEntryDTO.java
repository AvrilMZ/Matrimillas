package ar.uba.fi.ingsoft1.product_example.schemas.audit;

import ar.uba.fi.ingsoft1.product_example.model.audit.AuditAction;
import ar.uba.fi.ingsoft1.product_example.model.audit.AuditActorType;
import ar.uba.fi.ingsoft1.product_example.model.audit.AuditLogEntry;
import java.time.Instant;

public record AuditLogEntryDTO(
        Long id,
        AuditAction action,
        AuditActorType actorType,
        Long groupId,
        String groupName,
        Boolean groupDissolved,
        Instant createdAt) {

    public AuditLogEntryDTO(AuditLogEntry entry) {
        this(
                entry.getId(),
                entry.getAction(),
                entry.getActorType(),
                entry.getGroupId(),
                entry.getGroupName(),
                entry.getGroupDissolved(),
                entry.getCreatedAt());
    }
}
