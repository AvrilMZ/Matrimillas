package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotDeletableException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotOwnedException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityService;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    public ActivityDTO create(
            @PathVariable Long groupId, @Valid @RequestBody ActivityCreateDTO dto, Authentication authentication)
            throws UserNotFoundException, GroupNotFoundException, MissingPermissionsException {
        return activityService.create(groupId, dto, authentication.getName());
    }

    @GetMapping("/groups/{groupId}/activities")
    @ApiResponse(
            responseCode = "200",
            description = "Activities returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ActivityDTO.class))))
    @ApiResponse(responseCode = "403", description = "The authenticated user is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Group not found")
    public List<ActivityDTO> listByGroup(@PathVariable Long groupId, Authentication authentication)
            throws GroupNotFoundException, MissingPermissionsException {
        return activityService.listByGroup(groupId, authentication.getName());
    }

    @DeleteMapping("/groups/{groupId}/activities/{activityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an activity")
    @ApiResponse(responseCode = "204", description = "Activity deleted")
    @ApiResponse(responseCode = "404", description = "Activity not found")
    @ApiResponse(responseCode = "403", description = "The user does not have permission")
    @ApiResponse(responseCode = "409", description = "The completed activity cannot be deleted")
    public void delete(@PathVariable Long groupId, @PathVariable Long activityId, Authentication authentication)
            throws UserNotFoundException, ActivityNotFoundException, ActivityNotOwnedException,
                    ActivityNotDeletableException, GroupNotFoundException, MissingPermissionsException {
        activityService.delete(groupId, activityId, authentication.getName());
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

    @PostMapping("/groups/{groupId}/activities/{activityId}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit evidence for an activity")
    @ApiResponse(responseCode = "201", description = "Submission created")
    @ApiResponse(responseCode = "403", description = "User is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Activity or group not found")
    public TaskSubmissionDTO submitTask(
            @PathVariable Long groupId,
            @PathVariable Long activityId,
            @Valid @RequestBody TaskSubmissionCreateDTO dto,
            Authentication authentication)
            throws GroupNotFoundException, ActivityNotFoundException, UserNotFoundException,
                    MissingPermissionsException {
        return activityService.submitTask(groupId, activityId, dto, authentication.getName());
    }

    @GetMapping("/groups/{groupId}/activities/{activityId}/submissions")
    @Operation(summary = "List submissions for an activity")
    @ApiResponse(responseCode = "200", description = "Submissions returned")
    @ApiResponse(responseCode = "403", description = "User is not a member of the group")
    @ApiResponse(responseCode = "404", description = "Activity or group not found")
    public List<TaskSubmissionDTO> getSubmissionsByActivity(
            @PathVariable Long groupId, @PathVariable Long activityId, Authentication authentication)
            throws GroupNotFoundException, ActivityNotFoundException, MissingPermissionsException {
        return activityService.getSubmissionsByActivity(groupId, activityId, authentication.getName());
    }

    @PostMapping("/groups/{groupId}/submissions/{submissionId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Review a task submission (Reviewers or admins only)")
    @ApiResponse(responseCode = "201", description = "Review submitted")
    @ApiResponse(
            responseCode = "403",
            description = "User is not a reviewer/owner or tried to review their own submission")
    @ApiResponse(responseCode = "404", description = "Submission not found")
    @ApiResponse(responseCode = "409", description = "User has already reviewed this submission")
    public TaskReviewDTO reviewSubmission(
            @PathVariable Long groupId,
            @PathVariable Long submissionId,
            @Valid @RequestBody TaskReviewCreateDTO dto,
            Authentication authentication)
            throws GroupNotFoundException, NoSuchEntityException, MissingPermissionsException, ConflictException {
        return activityService.reviewSubmission(groupId, submissionId, dto, authentication.getName());
    }
}
