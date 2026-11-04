package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.RewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups/{groupId}/rewards")
@RequiredArgsConstructor
@Tag(name = "Rewards", description = "Endpoints for managing group rewards")
public class RewardRestController {

    private final RewardService rewardService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a reward", description = "Allows the group administrator to create a reward.")
    @ApiResponses(
            value = {
                @ApiResponse(
                        responseCode = "201",
                        description = "Reward created",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = RewardDTO.class))),
                @ApiResponse(responseCode = "400", description = "Missing name or cost, or cost is not positive"),
                @ApiResponse(
                        responseCode = "403",
                        description = "The authenticated user is not an administrator of the group"),
                @ApiResponse(responseCode = "404", description = "Group not found"),
                @ApiResponse(responseCode = "409", description = "A reward with that name already exists")
            })
    public RewardDTO createReward(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    Long groupId,
            @Valid @RequestBody RewardCreateDTO dto,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException, DuplicateEntityException {
        return rewardService.createReward(groupId, dto, userDetails.userId());
    }

    @GetMapping(produces = "application/json")
    @Operation(summary = "List group rewards", description = "Returns all available rewards of the group.")
    @ApiResponses(
            value = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Rewards returned",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        array = @ArraySchema(schema = @Schema(implementation = RewardDTO.class)))),
                @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    public List<RewardDTO> getRewards(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    Long groupId,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException {
        return rewardService.getRewards(groupId, userDetails.userId());
    }

    @PostMapping(path = "/{rewardId}/redeem")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Redeem a reward",
            description = "Spends the authenticated member's points in the group to redeem the given reward. "
                    + "The same reward can be redeemed multiple times.")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "204", description = "Reward redeemed"),
                @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Group or reward not found"),
                @ApiResponse(
                        responseCode = "409",
                        description = "Redeeming the reward would exceed the group's debt limit")
            })
    public void redeemReward(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    Long groupId,
            @Parameter(description = "Unique identifier of the reward", example = "1", required = true) @PathVariable
                    Long rewardId,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        rewardService.redeemReward(groupId, userDetails.userId(), rewardId);
    }
}
