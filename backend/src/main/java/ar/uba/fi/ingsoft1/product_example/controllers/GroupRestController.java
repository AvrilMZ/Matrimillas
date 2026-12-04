package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.AdminRoleConflictException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotKickSelfException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotLeaveGroupException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationNoLongerValidException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.services.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.services.GroupKickService;
import ar.uba.fi.ingsoft1.product_example.services.GroupLeaveService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
@Tag(name = "Groups")
class GroupRestController {

    private final GroupService groupService;
    private final GroupLeaveService groupLeaveService;
    private final GroupKickService groupKickService;
    private final GroupInvitationService groupInvitationService;
    private final TaskService taskService;
    private final UserService userService;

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
            @ParameterObject @ModelAttribute GroupSearchDTO filter, @AuthenticationPrincipal JwtUserDetails user) {
        return groupService.getGroupsVisibleToUserAsDTO(filter, user.userId());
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
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        return groupService
                .getGroupByIdForUser(id, user.userId())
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
    public GroupDTO createGroup(
            @Valid @NotNull @RequestBody GroupCreateDTO data, @AuthenticationPrincipal JwtUserDetails user)
            throws UserNotFoundException {
        Long userId = user.userId();
        var group = groupService.createGroupAsGroupDTO(data, userId);
        try {
            taskService.seedTasksForGroup(group.id(), userId);
        } catch (NoSuchEntityException e) {
            // This should not happen, as the group was just created.
            // If it does due to some kind of race condition we might as well
            // ignore it as seeding isnt all that important.
        }
        return group;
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
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException {
        return groupService.getMembersAsGroupMemberDTO(id, user.userId());
    }

    @GetMapping("/{groupId}/leaderboard")
    @Operation(summary = "Get group leaderboard")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(
            responseCode = "200",
            description = "Group leaderboard returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = LeaderboardEntryDTO.class))))
    public List<LeaderboardEntryDTO> getLeaderboard(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException {
        return groupService.getLeaderboard(groupId, user.userId());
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
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, UserNotFoundException, ConflictException {
        groupService.inviteMember(groupId, user.userId(), userService.getUserIdByIdentifier(data.recipientName()));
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
    @ApiResponse(responseCode = "409", description = "The group is dissolved")
    @ApiResponse(responseCode = "410", description = "Invitation expired or already accepted")
    public InvitationDetailsDTO getInvitationDetails(@PathVariable String token)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException, ConflictException {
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
    public void acceptInvitation(@PathVariable String token, @AuthenticationPrincipal JwtUserDetails user)
            throws UserNotFoundException, NoSuchEntityException, InvitationNoLongerValidException,
                    MissingPermissionsException, ConflictException {
        groupInvitationService.acceptInvitation(token, user.userId());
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
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException, UserNotFoundException {
        return groupService.changeMemberRole(
                groupId, user.userId(), userService.getUserIdByUsername(username), data.role());
    }

    @DeleteMapping("/{groupId}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Leave a group")
    @ApiResponse(responseCode = "204", description = "Group left successfully")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group or new owner not found")
    @ApiResponse(
            responseCode = "409",
            description = "The user is the only member, has a negative balance, or did not select a valid new owner")
    public void leaveGroup(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Username of the member who will become the new owner", example = "johndoe123")
                    @RequestParam(required = false)
                    String newOwnerUsername,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, CannotLeaveGroupException,
                    MemberNotFoundException, ConflictException {
        groupLeaveService.leaveGroup(groupId, user.userId(), newOwnerUsername);
    }

    @DeleteMapping("/{groupId}/members/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Kick a member from the group")
    @ApiResponse(responseCode = "204", description = "Member kicked successfully")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not the group administrator")
    @ApiResponse(responseCode = "404", description = "Group or member not found")
    @ApiResponse(responseCode = "409", description = "The authenticated user tries to kick themselves")
    public void kickMember(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Username of the member to kick", example = "johndoe123", required = true)
                    @PathVariable
                    String username,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, CannotKickSelfException,
                    MemberNotFoundException, ConflictException {
        groupKickService.kickMember(groupId, user.userId(), username);
    }

    @GetMapping("/{groupId}/leave-preview")
    @Operation(summary = "Get the points the current user would lose when leaving")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(
            responseCode = "200",
            description = "Leave preview returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = GroupLeavePreviewDTO.class)))
    public GroupLeavePreviewDTO getLeavePreview(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        return groupLeaveService.getLeavePreview(groupId, user.userId());
    }

    @PatchMapping("/{groupId}/debt-limit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set the group's debt limit")
    @ApiResponse(responseCode = "204", description = "Debt limit updated")
    @ApiResponse(responseCode = "400", description = "The request body is invalid")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not the group administrator")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public void changeDebtLimit(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Valid @NotNull @RequestBody DebtLimitUpdateDTO data,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        groupService.changeDebtLimit(groupId, user.userId(), data.debtLimit());
    }

    @PatchMapping("/{groupId}/points-validity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Set how many days the group's points remain valid",
            description = "Send a positive number of days, or null to use the application's default points validity"
                    + " (app.points.validity)")
    @ApiResponse(responseCode = "204", description = "Points validity updated")
    @ApiResponse(responseCode = "400", description = "The request body is invalid")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not the group administrator")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public void changePointsValidity(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Valid @NotNull @RequestBody PointsValidityUpdateDTO data,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        groupService.changePointsValidity(groupId, user.userId(), data.pointsValidityDays());
    }
}
