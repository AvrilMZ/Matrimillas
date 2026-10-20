package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionAppealDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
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
import org.springframework.security.core.Authentication;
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
            Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        var tasks = taskService.getTasksForGroupWithUser(groupId, filter, authentication.getName());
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
            @PathVariable Long taskId, @Valid @RequestBody ModifyTaskDTO taskUpdateDTO, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        var taskDTO = taskService.updateTaskWithUser(taskId, taskUpdateDTO, authentication.getName());
        return ResponseEntity.ok(taskDTO);
    }

    @DeleteMapping(path = "/tasks/{taskId}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "204", description = "Task deleted"),
                @ApiResponse(responseCode = "403", description = "User is not an administrator of the group"),
                @ApiResponse(responseCode = "404", description = "Task not found")
            })
    public ResponseEntity<Void> deleteTask(@PathVariable Long taskId, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        taskService.deleteTaskWithUser(taskId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(produces = "application/json", path = "/groups/{groupId}/tasks")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Task created"),
                @ApiResponse(responseCode = "403", description = "User is not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<TaskDTO> createTask(
            @PathVariable Long groupId, @Valid @RequestBody CreateTaskDTO createTaskDTO, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {

        var taskDTO = taskService.createTaskWithUser(groupId, authentication.getName(), createTaskDTO);
        return ResponseEntity.created(URI.create("/tasks/" + taskDTO.taskId())).body(taskDTO);
    }

    @PostMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    public ResponseEntity<TaskSubmissionDTO> submitTask(
            @PathVariable Long taskId, @Valid @RequestBody TaskSubmissionCreateDTO dto, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        return ResponseEntity.status(201).body(taskService.submitTask(taskId, dto, authentication.getName()));
    }

    @GetMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    public ResponseEntity<List<TaskSubmissionDTO>> getSubmissions(
            @PathVariable Long taskId, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException {
        return ResponseEntity.ok(taskService.getSubmissionsByTask(taskId, authentication.getName()));
    }

    @PostMapping(produces = "application/json", path = "/submissions/{submissionId}/reviews")
    public ResponseEntity<TaskReviewDTO> reviewSubmission(
            @PathVariable Long submissionId, @Valid @RequestBody TaskReviewCreateDTO dto, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return ResponseEntity.status(201)
                .body(taskService.reviewSubmission(submissionId, dto, authentication.getName()));
    }

    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Appeal created"),
                @ApiResponse(responseCode = "400", description = "Missing new evidence or comment"),
                @ApiResponse(
                        responseCode = "403",
                        description = "User is not the submitter or not a member of the group"),
                @ApiResponse(responseCode = "404", description = "Submission not found"),
                @ApiResponse(
                        responseCode = "409",
                        description = "Submission is not rejected, is already an appeal or has already been appealed")
            })
    @PostMapping(produces = "application/json", path = "/submissions/{appealedSubmissionId}/appeal")
    public ResponseEntity<TaskSubmissionDTO> submitAppeal(
            @PathVariable Long appealedSubmissionId,
            @Valid @RequestBody TaskSubmissionAppealDTO dto,
            Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return ResponseEntity.status(201)
                .body(taskService.submitAppeal(appealedSubmissionId, dto, authentication.getName()));
    }
}
