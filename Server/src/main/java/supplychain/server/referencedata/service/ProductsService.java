package supplychain.server.referencedata.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.referencedata.domain.Product;
import supplychain.server.referencedata.repository.ProductsRepository;
import java.util.List;
import java.util.Optional;

@Service
public class ProductsService {
    private final ProductsRepository productsRepository;

    public ProductsService(ProductsRepository productsRepository) {
        this.productsRepository = productsRepository;
    }

    public List<Product> getAll() {
        return productsRepository.findAll();
    }

    public Optional<Product> getById(Long id) {
        return productsRepository.findById(id);
    }

    public Optional<Product> getByOfficialCode(String officialCode) {
        return productsRepository.findByOfficialCode(officialCode);
    }

    @Transactional
    public Product create(Product product) {
        return productsRepository.save(product);
    }

    @Transactional
    public Product update(Long id, Product product) {
        return productsRepository.findById(id)
                .map(existing -> {
                    existing.setOfficialCode(product.getOfficialCode());
                    existing.setName(product.getName());
                    existing.setDescription(product.getDescription());
                    existing.setThermosensitive(product.getThermosensitive());
                    existing.setStorageTempMinC(product.getStorageTempMinC());
                    existing.setStorageTempMaxC(product.getStorageTempMaxC());
                    existing.setMinShelfLifeDays(product.getMinShelfLifeDays());
                    existing.setPackSize(product.getPackSize());
                    return productsRepository.save(existing);
                })
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }

    @Transactional
    public void delete(Long id) {
        productsRepository.findById(id)
                .map(existing -> {
                    existing.setActive(false);
                    return productsRepository.save(existing);
                })
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }
}
