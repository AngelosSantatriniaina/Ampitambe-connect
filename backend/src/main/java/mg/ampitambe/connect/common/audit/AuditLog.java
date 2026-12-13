package mg.ampitambe.connect.common.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Entrée du journal d'audit : écrite à chaque action sensible, jamais modifiée ni supprimée par l'application. */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    private UUID id;

    private UUID actorId;

    @Column(nullable = false)
    private String action;

    private String entityType;
    private String entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> details;

    private String ipAddress;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditLog() {}

    public AuditLog(
            UUID actorId, String action, String entityType, String entityId, Map<String, Object> details, String ip) {
        this.id = UUID.randomUUID();
        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.ipAddress = ip;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getAction() {
        return action;
    }
}
