package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationRequestDTO;
import ar.uba.fi.ingsoft1.product_example.model.group.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.model.group.invitation.InvitationDetailsDTO;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupMemberDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupSearchDTO;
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

    @GetMapping
    @Operation(summary = "List groups", description = "Returns groups whose names contain the optional search text.")
    @ApiResponse(
            responseCode = "200",
            description = "Groups returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupDTO.class))))
    public List<GroupDTO> getGroups(@ParameterObject @ModelAttribute GroupSearchDTO filter) {
        return groupService.getGroups(filter);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a group by ID")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(
            responseCode = "200",
            description = "Group returned",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupDTO.class)))
    public ResponseEntity<GroupDTO> getGroupById(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long id)
            throws NoSuchEntityException {
        return groupService.getGroupById(id).map(ResponseEntity::ok).orElseThrow(() -> new NoSuchEntityException(id));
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
        return groupService.createGroup(data, authentication.getName());
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "List group members")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(
            responseCode = "200",
            description = "Group members returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupMemberDTO.class))))
    public List<GroupMemberDTO> getMembers(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long id)
            throws GroupNotFoundException {
        return groupService.getMembers(id);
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
            throws GroupNotFoundException {
        groupService.inviteMember(groupId, authentication.getName(), data.recipientName());
    }

    @GetMapping("/invitations/{token}")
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
}
