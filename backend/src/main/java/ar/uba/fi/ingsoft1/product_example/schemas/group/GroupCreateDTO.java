package ar.uba.fi.ingsoft1.product_example.schemas.group;

import jakarta.validation.constraints.NotBlank;

public record GroupCreateDTO(@NotBlank String name) {}
