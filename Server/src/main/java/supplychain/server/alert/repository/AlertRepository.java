package supplychain.server.alert.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.alert.domain.Alert;
import supplychain.server.alert.domain.AlertStatus;

import java.util.Collection;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Optional<Alert> findByDedupKeyAndStatusIn(String dedupKey, Collection<AlertStatus> statuses);
}
