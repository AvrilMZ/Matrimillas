package ar.uba.fi.ingsoft1.product_example.products;

import jakarta.validation.constraints.NotBlank;

import java.util.Optional;

record ProductUpdateDTO(
        Optional<@NotBlank String> name,
        Optional<String> description
) {
    public Product applyTo(Product product) {
        name.ifPresent(product::setName);
        description.ifPresent(product::setDescription);
        return product;
    }
}
