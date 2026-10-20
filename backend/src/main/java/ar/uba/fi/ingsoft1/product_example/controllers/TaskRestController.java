package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.SubmissionCooldownException;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Tasks", description = "Operations related to tasks")
public class TaskRestController {

    private final TaskService taskService;

    @Autowired
    public TaskRestController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping(produces = "application/json", path = "/groups/{groupId}/tasks")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Tasks retrieved"),
                @ApiResponse(responseCode = "404", description = "Group not found"),
                @ApiResponse(responseCode = "403", description = "User is not a member of the group")
            })
    public ResponseEntity<List<TaskDTO>> getTasksForGroup(
            @PathVariable Long groupId,
            @ParameterObject @ModelAttribute TaskFilterDTO filter,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        var tasks = taskService.getTasksForGroupWithUser(groupId, filter, user.userId());
        return ResponseEntity.ok(tasks);
    }

    @PatchMapping(produces = "application/json", path = "/tasks/{taskId}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Task updated"),
                @ApiResponse(responseCode = "403", description = "User is not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Task not found")
            })
    public ResponseEntity<TaskDTO> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody ModifyTaskDTO taskUpdateDTO,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        var taskDTO = taskService.updateTaskWithUser(taskId, taskUpdateDTO, user.userId());
        return ResponseEntity.ok(taskDTO);
    }

    @DeleteMapping(path = "/tasks/{taskId}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "204", description = "Task deleted"),
                @ApiResponse(responseCode = "403", description = "User is not an administrator of the group"),
                @ApiResponse(responseCode = "404", description = "Task not found")
            })
    public ResponseEntity<Void> deleteTask(@PathVariable Long taskId, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        taskService.deleteTaskWithUser(taskId, user.userId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(produces = "application/json", path = "/groups/{groupId}/tasks")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Task created"),
                @ApiResponse(responseCode = "403", description = "User is not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Group not found"),
                @ApiResponse(responseCode = "409", description = "Creator is in the category cooldown period")
            })
    ResponseEntity<TaskDTO> createTask(
            @PathVariable Long groupId,
            @Valid @RequestBody CreateTaskDTO createTaskDTO,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {

        var taskDTO = taskService.createTaskWithUser(groupId, user.userId(), createTaskDTO);
        return ResponseEntity.created(URI.create("/tasks/" + taskDTO.taskId())).body(taskDTO);
    }

    @PostMapping(produces = "application/json", path = "/tasks/{taskId}/participants")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Participant assigned"),
                @ApiResponse(responseCode = "403", description = "User is not allowed to assign this participant"),
                @ApiResponse(responseCode = "404", description = "Task or group member not found"),
                @ApiResponse(responseCode = "409", description = "Task has reached its participant capacity")
            })
    public ResponseEntity<TaskDTO> assignParticipant(
            @PathVariable Long taskId,
            @RequestBody(required = false) AssignTaskParticipantDTO dto,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return ResponseEntity.ok(
                taskService.assignParticipantWithUser(taskId, dto == null ? null : dto.username(), user.userId()));
    }

    @PostMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Task submitted"),
                @ApiResponse(responseCode = "403", description = "User is not allowed to submit a task"),
                @ApiResponse(responseCode = "404", description = "Task not found"),
                @ApiResponse(
                        responseCode = "409",
                        description = "Task is not active or its participant limit has been exceeded"),
                @ApiResponse(responseCode = "429", description = "User is in cooldown period for submissions")
            })
    public ResponseEntity<TaskSubmissionDTO> submitTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskSubmissionCreateDTO dto,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException {
        return ResponseEntity.status(201).body(taskService.submitTaskWithUser(taskId, dto, user.userId()));
    }

    @GetMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    public ResponseEntity<List<TaskSubmissionDTO>> getSubmissions(
            @PathVariable Long taskId, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        return ResponseEntity.ok(taskService.getSubmissionsByTask(taskId, user.userId()));
    }

    @PostMapping(produces = "application/json", path = "/submissions/{submissionId}/reviews")
    public ResponseEntity<TaskReviewDTO> reviewSubmission(
            @PathVariable Long submissionId,
            @Valid @RequestBody TaskReviewCreateDTO dto,
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return ResponseEntity.status(201).body(taskService.reviewSubmission(submissionId, dto, user.userId()));
    }

    @PutMapping(produces = "application/json", path = "/tasks/{taskId}/valuations/{username}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Task valuation created or updated"),
                @ApiResponse(
                        responseCode = "403",
                        description = "User is not allowed to create or update task valuation for another user"),
                @ApiResponse(responseCode = "404", description = "Task not found"),
                @ApiResponse(responseCode = "409", description = "Task is not active or voting period is closed")
            })
    public ResponseEntity<?> createOrUpdateTaskValuation(
            @RequestParam Long taskId,
            @AuthenticationPrincipal JwtUserDetails user,
            @RequestParam String username,
            @RequestBody @Valid TaskValuationDTO value)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        if (!user.username().equals(username))
            throw new MissingPermissionsException("Cannot create or update task valuation for another user.");

        taskService.createOrUpdateTaskValuation(taskId, value.value(), user.userId());
        return ResponseEntity.ok().build();
    }

    @GetMapping(produces = "application/json", path = "/tasks/{taskId}/valuations")
    public ResponseEntity<List<HistoricalTaskValuationDTO>> getHistoricalTaskValuations(
            Long taskId, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        return ResponseEntity.ok().body(taskService.getHistoricalTaskValuationsWithUser(taskId, user.userId()));
    }
}
