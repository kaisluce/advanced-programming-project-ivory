package supplychain.server.alert.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/** Alert, mapped to the columns needed to raise one. UC5 will add the others (site, batch, follow-up...). */
@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    private AlertPriority priority;

    @Enumerated(EnumType.STRING)
    private AlertStatus status;

    private String title;
    private String message;

    /** "TYPE:object:id": at most one open alert per key (EF-ALR-02). */
    private String dedupKey;

    private int occurrenceCount;
    private Instant firstRaisedAt;
    private Instant lastRaisedAt;

    /** Account a SECURITY alert is about. */
    private Long subjectUserId;

    private Instant createdAt;
    private Instant updatedAt;

    @Version
    private Long version;

    /** Required by JPA. */
    protected Alert() {
    }

    public Alert(AlertType alertType, AlertPriority priority, String title, String message,
                 String dedupKey, Long subjectUserId) {
        Instant now = Instant.now();
        this.alertType = alertType;
        this.priority = priority;
        this.status = AlertStatus.NEW;
        this.title = title;
        this.message = message;
        this.dedupKey = dedupKey;
        this.subjectUserId = subjectUserId;
        this.occurrenceCount = 1;
        this.firstRaisedAt = now;
        this.lastRaisedAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** The same problem happened again while the alert is still open. */
    public void raiseAgain() {
        this.occurrenceCount++;
        this.lastRaisedAt = Instant.now();
        this.updatedAt = this.lastRaisedAt;
    }

    public Long getId() {
        return id;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public String getDedupKey() {
        return dedupKey;
    }

    public int getOccurrenceCount() {
        return occurrenceCount;
    }
}
