package supplychain.server.stock.service;

import org.springframework.stereotype.Service;
import supplychain.server.stock.domain.StockItem;
import supplychain.server.stock.repository.StockItemsRepository;

import java.util.List;
import java.util.Optional;

@Service
public class StockItemsService {
    private final StockItemsRepository stockItemsRepository;

    public StockItemsService(StockItemsRepository stockItemsRepository) {
        this.stockItemsRepository = stockItemsRepository;
    }

    public List<StockItem> getAllStockitems () {
        return stockItemsRepository.findAll();
    }

    public Optional<StockItem> getStockItembyId (Long stockItemId) {
        return stockItemsRepository.findById(stockItemId);
    }

    public List<StockItem> getByStockId (Long stockId) {
        return stockItemsRepository.findByStockId(stockId);
    }
}
