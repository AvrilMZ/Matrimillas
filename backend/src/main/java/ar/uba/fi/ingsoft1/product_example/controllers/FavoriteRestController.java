package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.schemas.favorite.FavoriteTaskDTO;
import ar.uba.fi.ingsoft1.product_example.services.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups/{groupId}/favorites")
@RequiredArgsConstructor
@Tag(name = "Favorites", description = "Tasks marked as favorite by the authenticated member")
class FavoriteRestController {

    private final FavoriteService favoriteService;

    @GetMapping(produces = "application/json")
    @Operation(summary = "List my favorite tasks in the group", description = "Most recently added first.")
    @ApiResponse(
            responseCode = "200",
            description = "Favorite tasks returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = FavoriteTaskDTO.class))))
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public List<FavoriteTaskDTO> getFavorites(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        return favoriteService.getFavorites(groupId, user.userId());
    }

    @PutMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Mark a task as favorite", description = "Idempotent: marking it twice has no effect.")
    @ApiResponse(responseCode = "204", description = "Task marked as favorite")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group or task not found in the group")
    public void addFavorite(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Unique identifier of the task", example = "1", required = true) @PathVariable
                    long taskId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        favoriteService.addFavorite(groupId, taskId, user.userId());
    }

    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Remove a task from favorites",
            description = "Idempotent: removing a non-favorite has no effect.")
    @ApiResponse(responseCode = "204", description = "Task removed from favorites")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public void removeFavorite(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Unique identifier of the task", example = "1", required = true) @PathVariable
                    long taskId,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        favoriteService.removeFavorite(groupId, taskId, user.userId());
    }
}
