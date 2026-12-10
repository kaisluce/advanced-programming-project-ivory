package supplychain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.model.Batch;

public interface BatchesRepository extends JpaRepository<Batch, Long> { }
