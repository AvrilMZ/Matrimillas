package ar.uba.fi.ingsoft1.product_example.schemas.session;

import jakarta.validation.constraints.NotBlank;

public record RefreshDTO(@NotBlank String refreshToken) {}
