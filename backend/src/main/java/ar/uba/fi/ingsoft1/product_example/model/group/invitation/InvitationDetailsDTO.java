package ar.uba.fi.ingsoft1.product_example.model.group.invitation;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "InvitationDetailsDTO", description = "Details of a pending group invitation")
public record InvitationDetailsDTO(
        @Schema(description = "Name of the group the user was invited to", example = "Group 1") String groupName,
        @Schema(description = "Username of the user who sent the invitation", example = "johndoe123")
                String inviterUsername) {}
