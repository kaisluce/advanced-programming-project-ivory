package supplychain.server.stock.dto;

import java.time.LocalDate;

public record StockLineResponse(
        String productName,
        String batchNumber,
        LocalDate expiryDate,
        int physicalQuantity,
        int reservedQuantity,
        int availableQuantity,
        String status) {
}
