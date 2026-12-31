package supplychain.server.stock.service;

import org.springframework.stereotype.Service;
import supplychain.server.referencedata.service.BatchesService;
import supplychain.server.referencedata.service.SitesService;
import supplychain.server.stock.dto.StockLineResponse;
import supplychain.server.referencedata.exception.SiteNotFoundException;
import supplychain.server.referencedata.domain.Batch;
import supplychain.server.stock.domain.Stock;
import supplychain.server.stock.domain.StockItem;
import supplychain.server.stock.repository.StocksRepository;
import supplychain.server.referencedata.service.ProductsService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class StocksService {

    private final StocksRepository stocksRepository;
    private final BatchesService batchesService;
    private final SitesService sitesService;
    private final StockItemsService stockItemsService;
    private final ProductsService productsService;

    public StocksService(StocksRepository stocksRepository, BatchesService batchesService, SitesService sitesService, StockItemsService stockItemsService, ProductsService productsService) {
        this.stocksRepository = stocksRepository;
        this.batchesService = batchesService;
        this.sitesService = sitesService;
        this.stockItemsService = stockItemsService;
        this.productsService = productsService;
    }

    public List<Stock> getAll() {
        return stocksRepository.findAll();
    }

    public Optional<Stock> getById(Long stockId) {
        return stocksRepository.findById(stockId);
    }

    public List<Stock> getBySiteId(Long siteId) {
        return stocksRepository.findBySiteId(siteId);
    }

    public List<StockLineResponse> getItemsBySiteId(Long siteId) {
        if (sitesService.getById(siteId).isEmpty()) {
            throw new SiteNotFoundException(siteId);
        }
        List<Stock> stocks = getBySiteId(siteId);
        List<StockLineResponse> stockLines = new ArrayList<>();
        for (Stock currStock : stocks){
            String productName = productsService.getById(currStock.getProductId()).orElseThrow().getName();
            Long stockId = currStock.getId();
            List<StockItem> currStockItems = stockItemsService.getByStockId(stockId);
            for (StockItem currStockItem : currStockItems){
                Long batchId = currStockItem.getBatchId();
                Optional<Batch> batch = batchesService.getById(batchId);
                if (batch.isPresent()) {
                    String batchNumber = batch.get().getBatchNumber();
                    LocalDate expiryDate = batch.get().getExpiryDate();
                    int physicalQuantity = currStockItem.getPhysicalQuantity();
                    int reservedQuantity = currStockItem.getReservedQuantity();
                    int availableQuantity = physicalQuantity - reservedQuantity;
                    String status = batch.get().getStatus();

                    stockLines.add(new StockLineResponse(
                            productName,
                            batchNumber,
                            expiryDate,
                            physicalQuantity,
                            reservedQuantity,
                            availableQuantity,
                            status));
                }
            }
        }
        return stockLines;
    }
}

