package ar.uba.fi.ingsoft1.product_example.products;

import ar.uba.fi.ingsoft1.product_example.brands.Brand;
import ar.uba.fi.ingsoft1.product_example.brands.BrandRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ar.uba.fi.ingsoft1.product_example.common.exception.ItemNotFoundException;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private ProductRepository productRepository;
    private BrandRepository brandRepository;

    private ProductService productService;

    private static final long ID = 1;
    private static final String NAME = "Product Name";
    private static final String DESCRIPTION = "Product Description";
    private static final Brand BRAND = new Brand(1L, "Brand");

    @BeforeEach
    void setup() {
        productRepository = mock();
        // any(): Product.equals() only compares id, so a fixed instance here would match too loosely
        when(productRepository.save(any(Product.class)))
                .thenReturn(new Product(ID, NAME, DESCRIPTION, BRAND));

        brandRepository = mock();
        when(brandRepository.findById(BRAND.getId())).thenReturn(Optional.of(BRAND));

        productService = new ProductService(productRepository, brandRepository);
    }

    @Test
    void createWritesToDatabase() throws Exception {
        var newProduct = new ProductCreateDTO(NAME, DESCRIPTION, BRAND.getId());
        productService.createProduct(newProduct);

        var savedProductCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(savedProductCaptor.capture());
        var savedProduct = savedProductCaptor.getValue();

        assertEquals(NAME, savedProduct.getName());
        assertEquals(DESCRIPTION, savedProduct.getDescription());
        assertEquals(BRAND, savedProduct.getBrand());
    }

    @Test
    void createReturnsCreatedProduct() throws Exception {
        var newProduct = new ProductCreateDTO(NAME, DESCRIPTION, BRAND.getId());
        var response = productService.createProduct(newProduct);
        assertEquals(response, new ProductDTO(ID, NAME, DESCRIPTION));
    }

    @Test
    void createWithMissingBrandFails() {
        var newProduct = new ProductCreateDTO(NAME, DESCRIPTION, 999L);
        assertThrows(ItemNotFoundException.class, () -> productService.createProduct(newProduct));
        verify(productRepository, never()).save(any(Product.class));
    }
}