package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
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
    private final UserService userService;

    @Autowired
    public TaskRestController(TaskService taskService, UserService userService) {
        this.taskService = taskService;
        this.userService = userService;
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
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        var tasks = taskService.getTasksForGroupWithUser(
                groupId, filter, userService.getUserIdByUsername(authentication.getName()));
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
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        var taskDTO = taskService.updateTaskWithUser(
                taskId, taskUpdateDTO, userService.getUserIdByUsername(authentication.getName()));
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
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        taskService.deleteTaskWithUser(taskId, userService.getUserIdByUsername(authentication.getName()));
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
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {

        var taskDTO = taskService.createTaskWithUser(
                groupId, userService.getUserIdByUsername(authentication.getName()), createTaskDTO);
        return ResponseEntity.created(URI.create("/tasks/" + taskDTO.taskId())).body(taskDTO);
    }

    @PostMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    public ResponseEntity<TaskSubmissionDTO> submitTask(
            @PathVariable Long taskId, @Valid @RequestBody TaskSubmissionCreateDTO dto, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        return ResponseEntity.status(201)
                .body(taskService.submitTaskWithUser(
                        taskId, dto, userService.getUserIdByUsername(authentication.getName())));
    }

    @GetMapping(produces = "application/json", path = "/tasks/{taskId}/submissions")
    public ResponseEntity<List<TaskSubmissionDTO>> getSubmissions(
            @PathVariable Long taskId, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        return ResponseEntity.ok(
                taskService.getSubmissionsByTask(taskId, userService.getUserIdByUsername(authentication.getName())));
    }

    @PostMapping(produces = "application/json", path = "/submissions/{submissionId}/reviews")
    public ResponseEntity<TaskReviewDTO> reviewSubmission(
            @PathVariable Long submissionId, @Valid @RequestBody TaskReviewCreateDTO dto, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, UserNotFoundException {
        return ResponseEntity.status(201)
                .body(taskService.reviewSubmission(
                        submissionId, dto, userService.getUserIdByUsername(authentication.getName())));
    }
}
