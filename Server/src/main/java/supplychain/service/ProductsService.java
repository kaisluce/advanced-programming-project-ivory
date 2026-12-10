package supplychain.service;

import org.springframework.stereotype.Service;
import supplychain.model.Products;
import supplychain.repository.ProductsRepository;
import java.util.List;
import java.util.Optional;

@Service
public class ProductsService {
    private final ProductsRepository productsRepository;

    public ProductsService(ProductsRepository productsRepository) {
        this.productsRepository = productsRepository;
    }

    public List<Products> getAllProducts() {
        return productsRepository.findAll();
    }

    public Optional<Products> getProductById(Long id) {
        return productsRepository.findById(id);
    }

    public Optional<Products> getProductByOfficialCode(String officialCode) {
        return productsRepository.findByOfficialCode(officialCode);
    }

    public Products createProduct(Products product) {
        return productsRepository.save(product);
    }

    public Products updateProduct(Long id, Products product) {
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
