package ar.uba.fi.ingsoft1.product_example.model.group;

import jakarta.validation.constraints.NotBlank;

public record InvitationRequestDTO(@NotBlank String recipientName) {}
