package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import ar.uba.fi.ingsoft1.product_example.schemas.common.PagedResponse;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.HistoricalTaskValuationDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskBonusPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskParticipantDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionEvidenceDTO;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveUsers() throws Exception {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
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
                1,
                List.of(new TaskParticipantDTO(CREATOR, 0)),
                CREATOR,
                LocalDate.now().plusDays(1),
                ApprovalMethod.NO_APPROVAL_NEEDED,
                TaskPriority.MEDIUM,
                List.of(EvidenceType.IMAGE),
                true,
                "Household",
                CREATOR,
                10L,
                new TaskBonusPreviewDTO(10L, 10L, false, List.of()));
    }

    private TaskSubmissionDTO submissionDTO() {
        return new TaskSubmissionDTO(
                SUBMISSION_ID,
                TASK_ID,
                CREATOR,
                "Done",
                List.of(new TaskSubmissionEvidenceDTO(1L, EvidenceType.IMAGE, "https://example.com/evidence")),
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
        when(taskService.getTasksForGroupWithUser(eq(GROUP_ID), any(), eq(1L), eq(0), eq(20)))
                .thenReturn(new PagedResponse<>(List.of(taskDTO()), 0, 20, 1, 1, true));

        mockMvc.perform(get("/groups/1/tasks"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].taskId").value(TASK_ID),
                        jsonPath("$.content[0].status").value("ACTIVE"),
                        jsonPath("$.content[0].title").value("Cook dinner"),
                        jsonPath("$.page").value(0),
                        jsonPath("$.size").value(20),
                        jsonPath("$.totalElements").value(1),
                        jsonPath("$.totalPages").value(1),
                        jsonPath("$.last").value(true));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void listTasksForwardsPaginationParams() throws Exception {
        when(taskService.getTasksForGroupWithUser(eq(GROUP_ID), any(), eq(1L), anyInt(), anyInt()))
                .thenReturn(new PagedResponse<>(List.of(), 3, 5, 0, 0, true));

        mockMvc.perform(get("/groups/1/tasks").param("page", "3").param("size", "5"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.page").value(3),
                        jsonPath("$.size").value(5));

        verify(taskService).getTasksForGroupWithUser(eq(GROUP_ID), any(), eq(1L), eq(3), eq(5));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void listTasksRejectsInvalidPaginationParams() throws Exception {
        mockMvc.perform(get("/groups/1/tasks").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/groups/1/tasks").param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/groups/1/tasks").param("size", "101")).andExpect(status().isBadRequest());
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

    @Test
    @WithMockUser(username = CREATOR)
    void createOrUpdateTaskValuationReturnsOk() throws Exception {
        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 5}"))
                .andExpect(status().isOk());

        verify(taskService).createOrUpdateTaskValuation(TASK_ID, 5L, 1L);
    }

    @Test
    @WithMockUser(username = "member")
    void createOrUpdateTaskValuationForAnotherUserReturnsForbidden() throws Exception {
        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 5}"))
                .andExpect(status().isForbidden());

        verify(taskService, never()).createOrUpdateTaskValuation(any(), anyLong(), any());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createOrUpdateTaskValuationWithValueBelowMinimumReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 0}"))
                .andExpect(status().isBadRequest());

        verify(taskService, never()).createOrUpdateTaskValuation(any(), anyLong(), any());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createOrUpdateTaskValuationOnClosedVotingPeriodReturnsConflict() throws Exception {
        doThrow(new ConflictException("Task valuation cannot be created or updated in the last 5 minutes of the hour."))
                .when(taskService)
                .createOrUpdateTaskValuation(eq(TASK_ID), anyLong(), eq(1L));

        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 5}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createOrUpdateTaskValuationOfMissingTaskReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException(TASK_ID))
                .when(taskService)
                .createOrUpdateTaskValuation(eq(TASK_ID), anyLong(), eq(1L));

        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 5}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createOrUpdateTaskValuationWithoutGroupMembershipReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("The user doesn't belong to the group"))
                .when(taskService)
                .createOrUpdateTaskValuation(eq(TASK_ID), anyLong(), eq(1L));

        mockMvc.perform(put("/tasks/10/valuations/user_1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void getHistoricalTaskValuationsReturnsOk() throws Exception {
        when(taskService.getHistoricalTaskValuationsWithUser(TASK_ID, 1L))
                .thenReturn(List.of(new HistoricalTaskValuationDTO(Instant.parse("2026-01-01T10:00:00Z"), 12L)));

        mockMvc.perform(get("/tasks/10/valuations"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].timestamp").value("2026-01-01T10:00:00Z"),
                        jsonPath("$[0].value").value(12));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void getHistoricalTaskValuationsWithoutGroupMembershipReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("The user doesn't belong to the group"))
                .when(taskService)
                .getHistoricalTaskValuationsWithUser(TASK_ID, 1L);

        mockMvc.perform(get("/tasks/10/valuations")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void getHistoricalTaskValuationsOfMissingTaskReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException(TASK_ID)).when(taskService).getHistoricalTaskValuationsWithUser(TASK_ID, 1L);

        mockMvc.perform(get("/tasks/10/valuations")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createTaskAcceptsFrontendPayload() throws Exception {
        when(taskService.createTaskWithUser(eq(GROUP_ID), eq(1L), any())).thenReturn(taskDTO());

        mockMvc.perform(
                        post("/groups/1/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"title":"Clean kitchen","maxMembersPerSubmission":1,"maxParticipants":1,"dueDate":"2026-10-21","approvalMethod":"NO_APPROVAL_NEEDED","priority":"MEDIUM","categoryName":"Household","initialValue":5}
                                """))
                .andExpectAll(status().isCreated(), jsonPath("$.taskId").value(TASK_ID));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createTaskToleratesMissingInitialValue() throws Exception {
        when(taskService.createTaskWithUser(eq(GROUP_ID), eq(1L), any())).thenReturn(taskDTO());

        mockMvc.perform(
                        post("/groups/1/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"title":"Clean kitchen","maxMembersPerSubmission":1,"maxParticipants":1,"dueDate":"2026-10-21","approvalMethod":"NO_APPROVAL_NEEDED","priority":"MEDIUM","categoryName":"Household"}
                                """))
                .andExpectAll(status().isCreated(), jsonPath("$.taskId").value(TASK_ID));
    }

    @Test
    @WithMockUser(username = CREATOR)
    void createTaskAcceptsSelectedParticipants() throws Exception {
        when(taskService.createTaskWithUser(eq(GROUP_ID), eq(1L), any())).thenReturn(taskDTO());

        mockMvc.perform(
                        post("/groups/1/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"title":"Clean kitchen","maxMembersPerSubmission":1,"maxParticipants":2,"dueDate":"2026-10-21","approvalMethod":"NO_APPROVAL_NEEDED","priority":"MEDIUM","categoryName":"Household","initialValue":5,"participantUsernames":["user_1","user_3"]}
                                """))
                .andExpectAll(status().isCreated(), jsonPath("$.taskId").value(TASK_ID));

        var captor = ArgumentCaptor.forClass(CreateTaskDTO.class);
        verify(taskService).createTaskWithUser(eq(GROUP_ID), eq(1L), captor.capture());
        assertEquals(List.of(CREATOR, REVIEWER), captor.getValue().participantUsernames());
    }
}
