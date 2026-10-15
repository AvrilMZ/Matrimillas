package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(name = "UpdateMemberRoleDTO", description = "Role to assign to a group member")
public record UpdateMemberRoleDTO(
        @NotNull(message = "Role is required")
                @Schema(description = "New role for the group member", example = "REVIEWER")
                GroupRole role) {}
