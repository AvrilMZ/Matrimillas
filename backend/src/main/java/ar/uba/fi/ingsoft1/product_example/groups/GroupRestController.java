package ar.uba.fi.ingsoft1.product_example.groups;

import ar.uba.fi.ingsoft1.product_example.groups.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.groups.invitation.InvitationDetailsDTO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
    public List<GroupDTO> getGroups(GroupSearchDTO filter) {
        return groupService.getGroups(filter);
    }

    @GetMapping("/{id}")
    public ResponseEntity<GroupDTO> getGroupById(@PathVariable long id) {
        return groupService
                .getGroupById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDTO createGroup(@Valid @RequestBody GroupCreateDTO data, Authentication authentication) {
        return groupService.createGroup(data, authentication.getName());
    }

    @GetMapping("/{id}/members")
    public List<GroupMemberDTO> getMembers(@PathVariable long id) {
        return groupService.getMembers(id);
    }

    @PostMapping("/{groupId}/invitations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void invite(
            @PathVariable long groupId, @Valid @RequestBody InvitationRequestDTO data, Authentication authentication) {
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
