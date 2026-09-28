package ar.uba.fi.ingsoft1.product_example.groups;

import jakarta.validation.constraints.NotBlank;

public record InvitationRequestDTO(@NotBlank String identifier) {}
