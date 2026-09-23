package ar.uba.fi.ingsoft1.product_example.brands;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BrandServiceTest {

    private BrandRepository brandRepository;
    private BrandService brandService;

    private static final long ID = 1;
    private static final String NAME = "Brand Name";

    @BeforeEach
    void setup() {
        brandRepository = mock();
        brandService = new BrandService(brandRepository);
    }

    @Test
    void createWritesToDatabase() {
        // Usamos any(Brand.class) en el stub en vez de pasarle un Brand "esperado":
        // antes de guardar, ese Brand todavía tiene id null, y como Brand.equals()
        // solo mira el id (ver Brand.java), cualquier Brand nuevo matchearía igual,
        // sin importar el nombre real. Con ArgumentCaptor sí verificamos el campo real
        // que el service efectivamente mandó a guardar.
        when(brandRepository.save(any(Brand.class))).thenReturn(new Brand(ID, NAME));

        brandService.createBrand(new BrandCreateDTO(NAME));

        var savedBrandCaptor = ArgumentCaptor.forClass(Brand.class);
        verify(brandRepository).save(savedBrandCaptor.capture());
        var savedBrand = savedBrandCaptor.getValue();

        assertEquals(NAME, savedBrand.getName());
    }

    @Test
    void createReturnsCreatedBrand() {
        when(brandRepository.save(any(Brand.class))).thenReturn(new Brand(ID, NAME));

        var response = brandService.createBrand(new BrandCreateDTO(NAME));

        assertEquals(ID, response.id());
        assertEquals(NAME, response.name());
    }

    @Test
    void getBrandByIdReturnsExistingBrand() {
        when(brandRepository.findById(ID)).thenReturn(Optional.of(new Brand(ID, NAME)));

        var response = brandService.getBrandById(ID);

        assertTrue(response.isPresent());
        assertEquals(NAME, response.get().name());
    }

    @Test
    void getBrandByIdReturnsEmptyWhenMissing() {
        when(brandRepository.findById(ID)).thenReturn(Optional.empty());

        var response = brandService.getBrandById(ID);

        assertTrue(response.isEmpty());
    }

    @Test
    void getBrandsReturnsAllBrandsMapped() {
        // Chequeamos que el mapeo Brand -> BrandDTO conserve el dato real, no solo
        // que la lista tenga el tamaño esperado.
        when(brandRepository.findAll()).thenReturn(List.of(new Brand(ID, NAME)));

        var response = brandService.getBrands();

        assertEquals(1, response.size());
        assertEquals(NAME, response.get(0).name());
    }
}
