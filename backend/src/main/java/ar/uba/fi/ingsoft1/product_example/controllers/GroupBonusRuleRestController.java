package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.InvalidDateRangeException;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateBonusRuleRequest;
import ar.uba.fi.ingsoft1.product_example.services.BonusRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/groups/{groupId}/bonus-rules")
@RequiredArgsConstructor
@Tag(name = "Bonus Rules", description = "Endpoints for managing group bonus rules")
public class GroupBonusRuleRestController {

    private final BonusRuleService bonusRuleService;

    @GetMapping(produces = "application/json")
    @Operation(
            summary = "List group bonus rules",
            description = "Returns all active bonus rules configured for a specific group.")
    @ApiResponse(
            responseCode = "200",
            description = "Bonus rules returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = BonusRuleDTO.class))))
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public List<BonusRuleDTO> getBonusRules(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException {
        return bonusRuleService.getBonusRules(groupId, userDetails.userId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create a bonus rule",
            description = "Allows the group administrator to create a contextual bonus rule.")
    @ApiResponse(
            responseCode = "201",
            description = "Bonus rule created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = BonusRuleDTO.class)))
    @ApiResponse(responseCode = "400", description = "Invalid rule parameters or date range")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not an administrator of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public BonusRuleDTO createBonusRule(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Valid @RequestBody CreateBonusRuleRequest dto,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException, InvalidDateRangeException, Exception {

        return bonusRuleService.createBonusRule(groupId, dto, userDetails.userId());
    }

    @DeleteMapping("/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete or deactivate a bonus rule")
    @ApiResponse(responseCode = "204", description = "Bonus rule deleted or deactivated")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not an administrator of the group")
    @ApiResponse(responseCode = "404", description = "Group or rule not found")
    public void deleteBonusRule(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Parameter(description = "Unique identifier of the bonus rule", example = "10", required = true)
                    @PathVariable
                    long ruleId,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException {
        bonusRuleService.deleteBonusRule(groupId, ruleId, userDetails.userId());
    }
}
