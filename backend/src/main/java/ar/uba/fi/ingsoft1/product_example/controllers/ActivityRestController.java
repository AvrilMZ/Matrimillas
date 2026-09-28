package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotOwnedException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityService;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
@Tag(name = "Activities", description = "Endpoints for managing activities")
public class ActivityRestController {

    private final ActivityService activityService;

    public ActivityRestController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping("/groups/{groupId}/activities")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(
            responseCode = "201",
            description = "Activity created",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ActivityDTO.class)))
    public ActivityDTO create(
            @PathVariable Long groupId,
            @Valid @RequestBody ActivityCreateDTO dto,
            // TODO: Reemplazar por extraccion desde JWT cuando se pueda
            //  Algo como: String username = authentication.getName();
            @RequestParam String username)
            throws UserNotFoundException, GroupNotFoundException {
        return activityService.create(groupId, dto, username);
    }

    @GetMapping("/groups/{groupId}/activities")
    @ApiResponse(
            responseCode = "200",
            description = "Activities returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ActivityDTO.class))))
    public List<ActivityDTO> listByGroup(@PathVariable Long groupId) {
        return activityService.listByGroup(groupId);
    }

    @DeleteMapping("/groups/{groupId}/activities/{activityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long groupId,
            @PathVariable Long activityId,
            // TODO: Reemplazar por extracción desde JWT cuando se pueda.
            //  Algo como: String username = authentication.getName();
            @RequestParam String username)
            throws UserNotFoundException, ActivityNotFoundException, ActivityNotOwnedException {
        activityService.delete(activityId, username);
    }

    @GetMapping("/activities/catalog")
    @ApiResponse(
            responseCode = "200",
            description = "Activity catalog returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ActivityDTO.class))))
    public List<ActivityDTO> getCatalog() {
        return activityService.getCatalog();
    }
}
