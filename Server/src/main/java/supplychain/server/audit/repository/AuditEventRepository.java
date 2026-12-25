package supplychain.server.audit.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.domain.AuditEvent;
import supplychain.server.audit.domain.AuditOutcome;

import java.net.InetAddress;
import java.time.Instant;
import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    /** Dates of the last events of one kind sent from one address, most recent first. */
    @Query("""
            select e.occurredAt from AuditEvent e
            where e.action = :action and e.ipAddress = :ipAddress and e.occurredAt > :since
            order by e.occurredAt desc
            """)
    List<Instant> findLastDates(@Param("action") AuditAction action,
                                @Param("ipAddress") InetAddress ipAddress,
                                @Param("since") Instant since,
                                Limit limit);

    long countByActionAndOutcomeAndActorUserIdAndOccurredAtAfter(
            AuditAction action, AuditOutcome outcome, Long actorUserId, Instant since);

    long countByActionAndActorUserIdAndOccurredAtAfter(AuditAction action, Long actorUserId, Instant since);
}
