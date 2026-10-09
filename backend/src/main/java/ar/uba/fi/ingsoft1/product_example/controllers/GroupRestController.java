package ar.uba.fi.ingsoft1.product_example.controllers;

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
import ar.uba.fi.ingsoft1.product_example.schemas.responses.InvalidRequestResponse;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
    @ApiResponse(
            responseCode = "200",
            description = "Groups returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupDTO.class))))
    @ApiResponse(
            responseCode = "400",
            description = "The request body is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    public List<GroupDTO> getGroups(@ParameterObject @ModelAttribute GroupSearchDTO filter) {
        return groupService.getGroups(filter);
    }

    @GetMapping("/{id}")
    @ApiResponse(
            responseCode = "200",
            description = "Group returned",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupDTO.class)))
    public ResponseEntity<GroupDTO> getGroupById(@PathVariable long id) {
        return groupService
                .getGroupById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(
            responseCode = "201",
            description = "Group created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupDTO.class)))
    public GroupDTO createGroup(@Valid @RequestBody GroupCreateDTO data, Authentication authentication)
            throws UserNotFoundException {
        return groupService.createGroup(data, authentication.getName());
    }

    @GetMapping("/{id}/members")
    @ApiResponse(
            responseCode = "200",
            description = "Group members returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = GroupMemberDTO.class))))
    public List<GroupMemberDTO> getMembers(@PathVariable long id) throws GroupNotFoundException {
        return groupService.getMembers(id);
    }

    @PostMapping("/{groupId}/invitations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void invite(
            @PathVariable long groupId, @Valid @RequestBody InvitationRequestDTO data, Authentication authentication)
            throws GroupNotFoundException {
        groupService.inviteMember(groupId, authentication.getName(), data.identifier());
    }

    @GetMapping("/invitations/{token}")
    public InvitationDetailsDTO getInvitationDetails(@PathVariable String token) {
        return groupInvitationService.getInvitationDetails(token);
    }

    @PostMapping("/invitations/{token}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acceptInvitation(@PathVariable String token, Authentication authentication) {
        groupInvitationService.acceptInvitation(token, authentication.getName());
    }
}
