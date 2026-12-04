package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.PointMovementService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/groups/{groupId}/movements")
@RequiredArgsConstructor
@Tag(name = "Movements", description = "Endpoints for group point movements")
public class PointMovementRestController {

    private final GroupService groupService;
    private final PointMovementService pointMovementService;

    @GetMapping(produces = "application/json")
    public List<PointMovementDTO> getMovements(@PathVariable Long groupId, @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException {

        groupService.getGroupByIdForUser(groupId, user.userId()).orElseThrow(() -> new GroupNotFoundException(groupId));

        return pointMovementService.getMovements(groupId, user.username());
    }
}
