package supplychain.server.audit.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import supplychain.server.user.domain.Role;

import java.net.InetAddress;
import java.time.Instant;
import java.util.Map;

/** One line of the audit log. Append-only: never changed or deleted (EF-AUD-04). */
@Entity
@Immutable
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    private AuditCategory category;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    private AuditOutcome outcome;

    /** Null when nobody is identified, for example an unknown e-mail. */
    private Long actorUserId;

    @Enumerated(EnumType.STRING)
    private Role actorRole;

    /** What the action was done on, for example "USER" and its id; both null when there is no target. */
    private String targetType;
    private Long targetId;

    @JdbcTypeCode(SqlTypes.INET)
    private InetAddress ipAddress;

    /** Never a password, a token, a link or a cookie (EF-AUD-03). */
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> details;

    /** Required by JPA. */
    protected AuditEvent() {
    }

    public AuditEvent(AuditCategory category, AuditAction action, AuditOutcome outcome,
                      Long actorUserId, Role actorRole, String targetType, Long targetId,
                      InetAddress ipAddress, Map<String, Object> details) {
        this.occurredAt = Instant.now();
        this.category = category;
        this.action = action;
        this.outcome = outcome;
        this.actorUserId = actorUserId;
        this.actorRole = actorRole;
        this.targetType = targetType;
        this.targetId = targetId;
        this.ipAddress = ipAddress;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public AuditCategory getCategory() {
        return category;
    }

    public AuditAction getAction() {
        return action;
    }

    public AuditOutcome getOutcome() {
        return outcome;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public Role getActorRole() {
        return actorRole;
    }

    public String getTargetType() {
        return targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public InetAddress getIpAddress() {
        return ipAddress;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
