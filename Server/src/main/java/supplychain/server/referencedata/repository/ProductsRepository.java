package supplychain.server.referencedata.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import supplychain.server.referencedata.domain.Product;
import java.util.Optional;

public interface ProductsRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByOfficialCode(String officialCode);
}
