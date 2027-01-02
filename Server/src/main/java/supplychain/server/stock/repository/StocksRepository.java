package supplychain.server.stock.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.stock.domain.Stock;

import java.util.List;

public interface StocksRepository extends JpaRepository<Stock, Long> {
    List<Stock> findBySiteId(Long siteId);
}
