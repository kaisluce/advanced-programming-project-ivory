package supplychain.server.referencedata.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.referencedata.domain.Batch;

public interface BatchesRepository extends JpaRepository<Batch, Long> { }
