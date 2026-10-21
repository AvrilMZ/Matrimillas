package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.transfer.SelfTransferException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferDTO;
import ar.uba.fi.ingsoft1.product_example.services.TransferService;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups/{groupId}/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfers")
class TransferRestController {

    private final TransferService transferService;

    @PostMapping(produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Transfer points to another group member")
    @ApiResponse(
            responseCode = "201",
            description = "Transfer completed",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransferDTO.class)))
    @ApiResponse(responseCode = "400", description = "The recipient is missing or the amount is not positive")
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group or recipient not found in the group")
    @ApiResponse(
            responseCode = "409",
            description = "The transfer exceeds the group's debt limit or the recipient is the sender")
    public TransferDTO transfer(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            @Valid @NotNull @RequestBody TransferCreateDTO data,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException, UserNotFoundException,
                    SelfTransferException, DebtLimitExceededException {
        return transferService.transfer(groupId, authentication.getName(), data);
    }

    @GetMapping(produces = "application/json")
    @Operation(summary = "List the group's transfer history", description = "Most recent transfers first.")
    @ApiResponse(
            responseCode = "200",
            description = "Transfer history returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = TransferDTO.class))))
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public List<TransferDTO> getTransfers(
            @Parameter(description = "Unique identifier of the group", example = "1", required = true) @PathVariable
                    long groupId,
            Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException, UserNotFoundException {
        return transferService.getTransfers(groupId, authentication.getName());
    }
}
