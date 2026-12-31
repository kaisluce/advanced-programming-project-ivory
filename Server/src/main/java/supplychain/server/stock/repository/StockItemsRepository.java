package supplychain.server.stock.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.stock.domain.StockItem;

import java.util.List;

public interface StockItemsRepository extends JpaRepository<StockItem, Long> {
    public List<StockItem> findByStockId(Long stockId);
}
