package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import ar.uba.fi.ingsoft1.product_example.services.PointBalanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/groups/{groupId}/balance")
@RequiredArgsConstructor
@Tag(name = "Movements", description = "Endpoints for group point movements")
public class PointBalanceRestController {

    private final PointBalanceService pointBalanceService;

    @GetMapping(produces = "application/json")
    @Operation(
            summary = "Get the current member's point balance",
            description = "Returns the balance in the group and the points that will expire soon.")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    @ApiResponse(
            responseCode = "200",
            description = "Balance returned",
            content =
                    @Content(mediaType = "application/json", schema = @Schema(implementation = PointBalanceDTO.class)))
    public PointBalanceDTO getBalance(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws GroupNotFoundException, MissingPermissionsException {
        return pointBalanceService.getBalance(groupId, user.userId());
    }
}
