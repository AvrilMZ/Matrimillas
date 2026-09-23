package ar.uba.fi.ingsoft1.product_example.brands;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class BrandRepositoryTest {

    @Autowired
    private BrandRepository brandRepository;

    @Test
    void findAllReturnsSavedBrandsWithTheirRealData() {
        // Guardamos dos brands y chequeamos findAll() comparando por campos (getName),
        // no por equals() de la entidad: Brand solo compara por id (ver
        // @EqualsAndHashCode.Include en Brand.java), así que un assertEquals contra la
        // entidad completa no detectaría un bug que devuelva el id correcto con el
        // nombre equivocado.
        var brand1 = brandRepository.save(new Brand("Brand 1"));
        var brand2 = brandRepository.save(new Brand("Brand 2"));

        var result = brandRepository.findAll();

        assertEquals(2, result.size());
        assertTrue(result.stream()
                .anyMatch(b -> b.getId().equals(brand1.getId()) && "Brand 1".equals(b.getName())));
        assertTrue(result.stream()
                .anyMatch(b -> b.getId().equals(brand2.getId()) && "Brand 2".equals(b.getName())));
    }

    @Test
    void findByIdReturnsBrandWithMatchingData() {
        var saved = brandRepository.save(new Brand("Nike"));

        var found = brandRepository.findById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("Nike", found.get().getName());
    }
}
