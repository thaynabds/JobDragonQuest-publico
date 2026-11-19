package dev.jobdragonquest.audit;

import dev.jobdragonquest.common.persistence.AssignedIdEntity;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registro imutável de uma operação relevante. Não guarda conteúdo sensível, só o que foi feito e sobre o quê. */
@Entity
@Table(name = "audit_log")
public class AuditEntry extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "entity_type", length = 40)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(length = 500)
    private String details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Posição na cadeia de hash (#265). Registros anteriores à cadeia ficam sem. */
    private Long seq;

    @Column(name = "prev_hash", length = 64)
    private String prevHash;

    @Column(length = 64)
    private String hash;

    protected AuditEntry() {
    }

    AuditEntry(UUID id, UUID userId, String action, String entityType, UUID entityId, String details, Instant createdAt, long seq,
            String prevHash, String hash) {
        this.id = id;
        this.userId = userId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.createdAt = createdAt;
        this.seq = seq;
        this.prevHash = prevHash;
        this.hash = hash;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Long getSeq() {
        return seq;
    }

    public String getPrevHash() {
        return prevHash;
    }

    public String getHash() {
        return hash;
    }
}
