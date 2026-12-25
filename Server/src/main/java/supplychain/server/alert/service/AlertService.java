package supplychain.server.alert.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.alert.domain.Alert;
import supplychain.server.alert.domain.AlertPriority;
import supplychain.server.alert.domain.AlertStatus;
import supplychain.server.alert.domain.AlertType;
import supplychain.server.alert.repository.AlertRepository;

import java.util.List;
import java.util.Optional;

@Service
public class AlertService {

    private static final List<AlertStatus> OPEN = List.of(AlertStatus.NEW, AlertStatus.ACKNOWLEDGED);

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    /**
     * Raises a SECURITY alert (EF-AUD-05), or counts one more occurrence of the open one.
     *
     * @param subjectUserId account concerned, or null
     */
    @Transactional
    public void raiseSecurity(String dedupKey, String title, String message, Long subjectUserId) {
        Optional<Alert> open = alertRepository.findByDedupKeyAndStatusIn(dedupKey, OPEN);
        if (open.isPresent()) {
            open.get().raiseAgain();
            return;
        }
        alertRepository.save(new Alert(
                AlertType.SECURITY, AlertPriority.HIGH, title, message, dedupKey, subjectUserId));
    }
}
