package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = TaskRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class TaskRestControllerTest {
    private static final Long GROUP_ID = 1L;
    private static final Long TASK_ID = 10L;
    private static final Long SUBMISSION_ID = 20L;
    private static final String CREATOR = "user_1";
    private static final String REVIEWER = "user_3";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private UserService userService;

    @BeforeEach
    void resolveUsers() throws Exception {
        TestAuthentication.installJwtPrincipal();
        when(userService.getUserIdByUsername(any())).thenAnswer(i -> switch (i.getArgument(0, String.class)) {
            case REVIEWER -> 3L;
            case "member" -> 2L;
            default -> 1L;
        });
    }

    private TaskDTO taskDTO() {
        return new TaskDTO(
                TASK_ID,
                TaskStatus.ACTIVE,
                "Cook dinner",
                1,
                new Date(System.currentTimeMillis() + 86_400_000),
                ApprovalMethod.NO_APPROVAL_NEEDED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                "Household",
                CREATOR,
                10L);
    }

    private TaskSubmissionDTO submissionDTO() {
        return new TaskSubmissionDTO(
                SUBMISSION_ID,
                TASK_ID,
                CREATOR,
                "Done",
                "https://example.com/evidence",
                TaskSubmissionStatus.PENDING,
                Instant.now(),
                null,
                null,
                false);
    }

    private TaskReviewDTO reviewDTO() {
        return new TaskReviewDTO(
                30L, SUBMISSION_ID, REVIEWER, TaskReviewResult.APPROVED, "Looks good", LocalDateTime.now());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void listTasksReturnsOk() throws Exception {
        when(taskService.getTasksForGroupWithUser(eq(GROUP_ID), any(), eq(1L))).thenReturn(List.of(taskDTO()));

        mockMvc.perform(get("/groups/1/tasks"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].taskId").value(TASK_ID),
                        jsonPath("$[0].status").value("ACTIVE"),
                        jsonPath("$[0].title").value("Cook dinner"));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void submitTaskWithMultipartFileReturnsCreated() throws Exception {
        when(taskService.submitTaskWithUser(eq(TASK_ID), any(), eq(1L))).thenReturn(submissionDTO());

        mockMvc.perform(multipart("/tasks/10/submissions")
                        .file(new MockMultipartFile("file", "evidence.png", "image/png", "evidence".getBytes()))
                        .param("type", "IMAGE")
                        .param("comment", "Done"))
                .andExpectAll(status().isCreated(), jsonPath("$.taskId").value(TASK_ID));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void submitTaskWithoutEvidenceTypeReturnsCreated() throws Exception {
        when(taskService.submitTaskWithUser(eq(TASK_ID), any(), eq(1L))).thenReturn(submissionDTO());

        mockMvc.perform(multipart("/tasks/10/submissions").param("comment", "No attachment"))
                .andExpect(status().isCreated());

        verify(taskService, times(1)).submitTaskWithUser(any(), any(), any());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void submitTaskWithMissingEvidenceReturnsBadRequest() throws Exception {
        doThrow(new InvalidEvidenceException("Evidence file is required"))
                .when(taskService)
                .submitTaskWithUser(eq(TASK_ID), any(), eq(1L));

        mockMvc.perform(multipart("/tasks/10/submissions").param("type", "IMAGE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void listTaskSubmissionsReturnsOk() throws Exception {
        when(taskService.getSubmissionsByTask(TASK_ID, 1L)).thenReturn(List.of(submissionDTO()));

        mockMvc.perform(get("/tasks/10/submissions"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[0].taskId").value(TASK_ID),
                        jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @WithMockUser(username = REVIEWER)
    void reviewSubmissionReturnsCreated() throws Exception {
        when(taskService.reviewSubmission(eq(SUBMISSION_ID), any(), eq(3L))).thenReturn(reviewDTO());

        mockMvc.perform(post("/submissions/20/reviews")
                        .content("{\"result\":\"APPROVED\",\"comment\":\"Looks good\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.submissionId").value(SUBMISSION_ID),
                        jsonPath("$.reviewerUsername").value(REVIEWER),
                        jsonPath("$.result").value("APPROVED"));
    }

    @Test
    @WithMockUser(username = REVIEWER)
    void reviewSubmissionWithoutResultReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/submissions/20/reviews")
                        .content("{\"comment\":\"Missing result\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(taskService, never()).reviewSubmission(any(), any(), any());
    }

    @Test
    @WithMockUser(username = REVIEWER)
    void duplicateReviewReturnsConflict() throws Exception {
        doThrow(new ConflictException("You've already sent a review for this task submission."))
                .when(taskService)
                .reviewSubmission(eq(SUBMISSION_ID), any(), eq(3L));

        mockMvc.perform(post("/submissions/20/reviews")
                        .content("{\"result\":\"APPROVED\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = REVIEWER)
    void missingSubmissionReturnsNotFound() throws Exception {
        doThrow(new TaskSubmissionNotFoundException(SUBMISSION_ID))
                .when(taskService)
                .reviewSubmission(eq(SUBMISSION_ID), any(), eq(3L));

        mockMvc.perform(post("/submissions/20/reviews")
                        .content("{\"result\":\"APPROVED\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin")
    void deleteTaskReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/tasks/10")).andExpect(status().isNoContent());

        verify(taskService).deleteTaskWithUser(TASK_ID, 1L);
    }

    @Test
    @WithMockUser(username = "member")
    void deleteTaskWithoutPermissionReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("Administrator role required"))
                .when(taskService)
                .deleteTaskWithUser(TASK_ID, 2L);

        mockMvc.perform(delete("/tasks/10")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void deleteMissingTaskReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException(TASK_ID)).when(taskService).deleteTaskWithUser(TASK_ID, 1L);

        mockMvc.perform(delete("/tasks/10")).andExpect(status().isNotFound());
    }
}
