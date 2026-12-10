package supplychain.service;

import org.springframework.stereotype.Service;
import supplychain.model.Product;
import supplychain.repository.ProductsRepository;
import java.util.List;
import java.util.Optional;

@Service
public class ProductsService {
    private final ProductsRepository productsRepository;

    public ProductsService(ProductsRepository productsRepository) {
        this.productsRepository = productsRepository;
    }

    public List<Product> getAllProducts() {
        return productsRepository.findAll();
    }

    public Optional<Product> getProductById(Long id) {
        return productsRepository.findById(id);
    }

    public Optional<Product> getProductByOfficialCode(String officialCode) {
        return productsRepository.findByOfficialCode(officialCode);
    }

    public Product createProduct(Product product) {
        return productsRepository.save(product);
    }

    public Product updateProduct(Long id, Product product) {
        return productsRepository.findById(id)
                .map(existing -> {
                    existing.setId(product.getId());
                    return productsRepository.save(existing);
                })
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }

    public void deleteProduct(Long id) {
        productsRepository.deleteById(id);
    }
}
