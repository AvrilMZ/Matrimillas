package ar.uba.fi.ingsoft1.product_example.groups;

import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserService;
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
public class GroupRestController {

    private final GroupService groupService;
    private final UserService userService;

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
        User creator = userService.getByUsername(authentication.getName());
        return groupService.createGroup(data, creator);
    }

    @GetMapping("/{id}/members")
    public List<GroupMemberDTO> getMembers(@PathVariable long id) {
        return groupService.getMembers(id);
    }
}
