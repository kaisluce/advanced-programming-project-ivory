package supplychain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.model.Site;

public interface SitesRepository extends JpaRepository<Site, Long> {
}
