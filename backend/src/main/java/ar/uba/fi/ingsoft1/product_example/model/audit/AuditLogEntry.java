package ar.uba.fi.ingsoft1.product_example.model.audit;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "audit_log_entries")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditActorType actorType;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "group_name")
    private String groupName;

    @Column(name = "group_dissolved")
    private Boolean groupDissolved;

    @Column(nullable = false)
    private Instant createdAt;

    public AuditLogEntry(
            AuditAction action,
            AuditActorType actorType,
            Long groupId,
            String groupName,
            Boolean groupDissolved,
            Instant createdAt) {
        this.action = action;
        this.actorType = actorType;
        this.groupId = groupId;
        this.groupName = groupName;
        this.groupDissolved = groupDissolved;
        this.createdAt = createdAt;
    }
}
