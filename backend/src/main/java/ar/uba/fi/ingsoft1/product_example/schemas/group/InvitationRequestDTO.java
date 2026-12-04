package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "InvitationRequestDTO", description = "User to invite to a group")
public record InvitationRequestDTO(
        @Schema(description = "Username or email address of the recipient", example = "johndoe123") @NotBlank
                String recipientName) {}
