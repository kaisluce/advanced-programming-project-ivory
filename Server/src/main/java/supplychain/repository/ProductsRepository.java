package supplychain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.model.Product;
import java.util.Optional;

public interface ProductsRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByOfficialCode(String officialCode);
}
