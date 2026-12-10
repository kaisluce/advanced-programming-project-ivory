package supplychain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.model.Stock;

import java.util.List;

public interface StocksRepository extends JpaRepository<Stock, Long> {
    List<Stock> findBySiteId(Long siteId);
}
