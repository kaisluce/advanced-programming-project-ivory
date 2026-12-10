package supplychain.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import supplychain.model.Products;
import java.util.Optional;

public interface ProductsRepository extends JpaRepository<Products, Long> {
    @Query("SELECT p FROM Products p WHERE p.officialCode = :officialCode")
    Optional<Products> findByOfficialCode(@Param("officialCode") String officialCode);
}
