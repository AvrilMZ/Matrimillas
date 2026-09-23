package ar.uba.fi.ingsoft1.product_example.products;

import ar.uba.fi.ingsoft1.product_example.brands.Brand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record ProductCreateDTO(
        @NotBlank String name,
        @NotNull String description,
        long brandId
) {
    public Product asProduct(Brand brand) {
        return new Product(name, description, brand);
    }
}
