package supplychain.server.referencedata.service;

import org.springframework.stereotype.Service;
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

    public Product create(Product product) {
        return productsRepository.save(product);
    }

    public Product update(Long id, Product product) {
        return productsRepository.findById(id)
                .map(existing -> {
                    existing.setId(product.getId());
                    return productsRepository.save(existing);
                })
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }

    public void delete(Long id) {
        productsRepository.deleteById(id);
    }
}
