package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "GroupMemberDTO", description = "A user's membership and role in a group")
public record GroupMemberDTO(
        @Schema(description = "Username of the group member", example = "johndoe123") String username,
        @Schema(description = "Role assigned to the member in this group", example = "MEMBER") GroupRole role,
        @Schema(
                        description = "Whether the member is under review in this group",
                        example = "false")
                boolean underReview,
        @Schema(
                        description = "Approved deliveries still needed to leave the under review state",
                        example = "2")
                int approvalsMissingToExitReview) {}
