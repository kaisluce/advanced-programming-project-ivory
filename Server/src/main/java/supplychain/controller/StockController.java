package supplychain.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import supplychain.dto.StockLineResponse;
import supplychain.service.StocksService;

import java.util.List;

@RestController
public class StockController {

    private final StocksService stocksService;

    public StockController(StocksService stocksService) {
        this.stocksService = stocksService;
    }

    @GetMapping("/sites/{siteId}/stock")
    public List<StockLineResponse> getStockItemsBySiteId(@PathVariable Long siteId) {
        return stocksService.getItemsBySiteId(siteId);
    }
}
