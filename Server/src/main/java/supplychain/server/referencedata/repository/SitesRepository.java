package supplychain.server.referencedata.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.referencedata.domain.Site;

public interface SitesRepository extends JpaRepository<Site, Long> {
}
