package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.AdminRoleConflictException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.services.BonusRuleService;
import ar.uba.fi.ingsoft1.product_example.services.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
@Tag(name = "Groups")
class GroupRestController {

    private final GroupService groupService;
    private final GroupInvitationService groupInvitationService;
    private final BonusRuleService bonusRuleService;

    @GetMapping
    @Operation(summary = "List groups", description = "Returns groups whose names contain the optional search text.")
    @ApiResponse(
            responseCode = "200",
            description = "Groups returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupDTO.class))))
    public List<GroupDTO> getGroups(
            @ParameterObject @ModelAttribute GroupSearchDTO filter, Authentication authentication) {
        return groupService.getGroupsVisibleToUserAsDTO(filter, authentication.getName());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a group by ID")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(
            responseCode = "200",
            description = "Group returned",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupDTO.class)))
    public ResponseEntity<GroupDTO> getGroupById(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long id,
            Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        return groupService
                .getGroupByIdForUser(id, authentication.getName())
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new NoSuchEntityException(id));
    }

    @PostMapping(produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a group")
    @ApiResponse(
            responseCode = "201",
            description = "Group created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupDTO.class)))
    public GroupDTO createGroup(@Valid @NotNull @RequestBody GroupCreateDTO data, Authentication authentication)
            throws UserNotFoundException {
        return groupService.createGroupAsGroupDTO(data, authentication.getName());
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "List group members")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(
            responseCode = "200",
            description = "Group members returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupMemberDTO.class))))
    public List<GroupMemberDTO> getMembers(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long id,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException {
        return groupService.getMembersAsGroupMemberDTO(id, authentication.getName());
    }

    @PostMapping("/{groupId}/invitations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Invite a user to a group")
    @ApiResponse(responseCode = "202", description = "Invitation accepted")
    @ApiResponse(responseCode = "404", description = "Group or user not found")
    @ApiResponse(responseCode = "409", description = "User already belongs to the group or has a pending invitation")
    public void invite(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Valid @RequestBody InvitationRequestDTO data,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException, UserNotFoundException {
        groupService.inviteMember(groupId, authentication.getName(), data.recipientName());
    }

    @GetMapping(path = "/invitations/{token}", produces = "application/json")
    @Operation(summary = "Get invitation details")
    @Parameter(
            name = "token",
            description = "Invitation token",
            example = "f4f6f7e8d9c0b1a2",
            required = true,
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.PATH)
    @ApiResponse(
            responseCode = "200",
            description = "Invitation details returned",
            content = @Content(schema = @Schema(implementation = InvitationDetailsDTO.class)))
    @ApiResponse(responseCode = "404", description = "Invitation not found")
    @ApiResponse(responseCode = "410", description = "Invitation expired or already accepted")
    public InvitationDetailsDTO getInvitationDetails(@PathVariable String token) {
        return groupInvitationService.getInvitationDetails(token);
    }

    @PostMapping("/invitations/{token}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Accept a group invitation")
    @Parameter(
            name = "token",
            description = "Invitation token",
            example = "f4f6f7e8d9c0b1a2",
            required = true,
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.PATH)
    @ApiResponse(responseCode = "204", description = "Invitation accepted")
    @ApiResponse(responseCode = "404", description = "Invitation not found")
    @ApiResponse(responseCode = "403", description = "Invitation belongs to another user")
    @ApiResponse(responseCode = "409", description = "User already belongs to the group")
    @ApiResponse(responseCode = "410", description = "Invitation expired or already accepted")
    public void acceptInvitation(@PathVariable String token, Authentication authentication) {
        groupInvitationService.acceptInvitation(token, authentication.getName());
    }

    @PatchMapping("/{groupId}/members/{username}")
    @Operation(summary = "Update a group member's role")
    @ApiResponse(
            responseCode = "200",
            description = "Member role updated",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupMemberDTO.class)))
    @ApiResponse(responseCode = "400", description = "The request body is invalid")
    @ApiResponse(responseCode = "401", description = "Authentication is required")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not the group administrator")
    @ApiResponse(responseCode = "404", description = "Group or member not found")
    @ApiResponse(responseCode = "409", description = "The requested role conflicts with the group administrator role")
    public GroupMemberDTO changeMemberRole(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Username of the member whose role will be updated", example = "johndoe123")
                    @PathVariable
                    String username,
            @Valid @NotNull @RequestBody UpdateMemberRoleDTO data,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException {
        return groupService.changeMemberRole(groupId, authentication.getName(), username, data.role());
    }

    @PostMapping(path = "/{groupId}/bonus-rules", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create a bonus rule for a group",
            description = "Allows the group administrator to configure contextual bonus rules (e.g. sum or product factor based on system conditions or date ranges).")
    @ApiResponse(
            responseCode = "201",
            description = "Bonus rule created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = BonusRuleDTO.class)))
    @ApiResponse(responseCode = "400", description = "Invalid rule parameters or date range")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not an administrator or owner of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public BonusRuleDTO createBonusRule(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
            long groupId,
            @Valid @NotNull @RequestBody BonusRuleCreateDTO data,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException {
        return bonusRuleService.createBonusRule(groupId, data, authentication.getName());
    }
}
