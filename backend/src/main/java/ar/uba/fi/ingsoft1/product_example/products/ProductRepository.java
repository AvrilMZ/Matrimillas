package ar.uba.fi.ingsoft1.product_example.products;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    // Stringly-typed generated query, see
    // https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html
    List<Product> findByNameContaining(String namePart);

    void deleteById(Long id);
}
