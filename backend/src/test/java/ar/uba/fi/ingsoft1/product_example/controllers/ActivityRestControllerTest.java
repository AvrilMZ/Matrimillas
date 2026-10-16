package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotDeletableException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotOwnedException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityService;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityStatus;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskSubmissionNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.FileEvidenceDTO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Web Layer Tests
 * SCRUM-49: Activities
 *
 * The ActivityService is mocked; only the HTTP contract is verified.
 * - routing, status codes, request validation, error mapping and authentication.
 */
@WebMvcTest(controllers = ActivityRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class ActivityRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final Long ACTIVITY_ID = 10L;
    private static final String ACTIVITY_NAME = "Cook dinner";
    private static final String ACTIVITY_CREATOR = "user_1";
    private static final String OTHER_MEMBER = "user_3";

    private static final String ACTIVITIES_URL = "/groups/1/activities";
    private static final String ACTIVITY_URL = "/groups/1/activities/10";
    private static final String CATALOG_URL = "/activities/catalog";
    private static final String SUBMISSIONS_URL = "/groups/1/activities/10/submissions";
    private static final String REVIEW_URL = "/groups/1/submissions/20/reviews";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ActivityService activityService;

    /**
     * Builds the DTO the service would return.
     */
    private ActivityDTO createActivityDTO() {
        return new ActivityDTO.Builder()
                .id(ACTIVITY_ID)
                .name(ACTIVITY_NAME)
                .description("Pasta")
                .status(ActivityStatus.ACTIVE)
                .isPredefined(false)
                .createdByUsername(ACTIVITY_CREATOR)
                .build();
    }

    /**
     * Builds a creation request with the given JSON body.
     */
    private MockHttpServletRequestBuilder createRequest(String body, String username) {
        return post(ACTIVITIES_URL).param("username", username).content(body).contentType(MediaType.APPLICATION_JSON);
    }

    /* ====== CREATION TESTS - SCRUM-48 ====== */

    /**
     * S-48 | "On confirmation, the activity must be persisted and published
     * within the group"
     *
     * Test: A valid request returns 201 Created and the created activity in the body.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityReturnsCreated() throws Exception {
        when(activityService.create(eq(GROUP_ID), any(), eq(ACTIVITY_CREATOR))).thenReturn(createActivityDTO());

        MockHttpServletRequestBuilder request =
                createRequest("{\"name\":\"Cook dinner\",\"description\":\"Pasta\"}", ACTIVITY_CREATOR);

        mockMvc.perform(request)
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.name").value(ACTIVITY_NAME),
                        jsonPath("$.status").value("ACTIVE"),
                        jsonPath("$.createdByUsername").value(ACTIVITY_CREATOR));
    }

    /**
     * S-48 | "The user should be able to add a name to the activity, optionally a
     * description and a deadline"
     *
     * Test: Only the name is required, so a request carrying nothing else still succeeds.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityWithOnlyNameReturnsCreated() throws Exception {
        when(activityService.create(eq(GROUP_ID), any(), eq(ACTIVITY_CREATOR))).thenReturn(createActivityDTO());

        MockHttpServletRequestBuilder request = createRequest("{\"name\":\"Cook dinner\"}", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isCreated());
    }

    /**
     * S-48 | "The user should be able to add a name to the activity"
     *
     * Test: The name is mandatory, so a blank one is rejected with 400 and the service
     * is never reached.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityWithBlankNameReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = createRequest("{\"name\":\"   \"}", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(activityService, never()).create(any(), any(), any());
    }

    /**
     * S-48 | "The user should be able to add a name to the activity"
     *
     * Test: A request with an empty name field is rejected with 400.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityWithoutNameReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = createRequest("{\"description\":\"No name here\"}", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(activityService, never()).create(any(), any(), any());
    }

    /**
     * S-48 | No acceptance criterion.
     * Traced to the @FutureOrPresent constraint on ActivityCreateDTO.deadline.
     *
     * Test: A deadline in the past is rejected with 400. Worth confirming with the PO,
     * since the rule only exists in the code.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityWithPastDeadlineReturnsBadRequest() throws Exception {
        String body =
                "{\"name\":\"Cook dinner\",\"deadline\":\"" + LocalDate.now().minusDays(1) + "\"}";

        MockHttpServletRequestBuilder request = createRequest(body, ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(activityService, never()).create(any(), any(), any());
    }

    /**
     * S-48 | No acceptance criterion.
     * Traced to GlobalControllerExceptionHandler.handleHttpMessageNotReadable.
     *
     * Test: A malformed JSON body is rejected with 400 instead of failing with a 500.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void createActivityWithMalformedBodyReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = createRequest("{\"name\":", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isBadRequest());
    }

    /* ====== DELETION TESTS - SCRUM-56 ====== */

    /**
     * S-56 | "Once deleted, the activity should not be found in the group's
     * activity list"
     *
     * Test: A successful deletion returns 204 and forwards the request to
     * the service.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void deleteActivityReturnsNoContent() throws Exception {
        MockHttpServletRequestBuilder request = delete(ACTIVITY_URL).param("username", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isNoContent());

        verify(activityService).delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR);
    }

    /**
     * S-56 | "Group members should not be able to access or modify a deleted activity"
     *
     * Test: Deleting an activity that does not exist is mapped to 404.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void deleteMissingActivityReturnsNotFound() throws Exception {
        doThrow(new ActivityNotFoundException(ACTIVITY_ID))
                .when(activityService)
                .delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR);

        MockHttpServletRequestBuilder request = delete(ACTIVITY_URL).param("username", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isNotFound());
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able to
     * delete the activity"
     *
     * Test: A member without permission gets 403 Forbidden.
     */
    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void deleteActivityWithoutPermissionReturnsForbidden() throws Exception {
        doThrow(new ActivityNotOwnedException(ACTIVITY_ID, OTHER_MEMBER))
                .when(activityService)
                .delete(GROUP_ID, ACTIVITY_ID, OTHER_MEMBER);

        MockHttpServletRequestBuilder request = delete(ACTIVITY_URL).param("username", OTHER_MEMBER);

        mockMvc.perform(request).andExpect(status().isForbidden());
    }

    /**
     * S-56 | "A completed activity cannot be deleted, neither by its creator nor
     * by the group's admin."
     *
     * Test: Deleting a completed activity is rejected and returns state
     * conflict.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void deleteCompletedActivityReturnsConflict() throws Exception {
        doThrow(new ActivityNotDeletableException(ACTIVITY_ID))
                .when(activityService)
                .delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR);

        MockHttpServletRequestBuilder request = delete(ACTIVITY_URL).param("username", ACTIVITY_CREATOR);

        mockMvc.perform(request).andExpect(status().isConflict());
    }

    /* ====== LISTING AND CATALOG TESTS - SCRUM-48 / SCRUM-52 ====== */

    /**
     * S-48 | "The activity's status must be visible to the other group members"
     *
     * Test: The group activity list is returned as a JSON array with 200 OK, carrying
     * the fields other members need to see.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void listGroupActivitiesReturnsOk() throws Exception {
        when(activityService.listByGroup(GROUP_ID, ACTIVITY_CREATOR)).thenReturn(List.of(createActivityDTO()));

        mockMvc.perform(get(ACTIVITIES_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].name").value(ACTIVITY_NAME),
                        jsonPath("$[0].status").value("ACTIVE"));
    }

    /**
     * S-52 | "A catalog of predefined activities must be available within the group"
     *
     * Test: The catalog endpoint answers 200 with the predefined activities.
     */
    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void getCatalogReturnsOk() throws Exception {
        when(activityService.getCatalog()).thenReturn(List.of(createActivityDTO()));

        mockMvc.perform(get(CATALOG_URL))
                .andDo(print())
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(1));
    }

    /* ====== SUBMISSION AND REVIEW TESTS - SCRUM-38 ====== */

    private TaskSubmissionDTO createSubmissionDTO() {
        return new TaskSubmissionDTO(
                20L,
                ACTIVITY_ID,
                ACTIVITY_CREATOR,
                "Deje la evidencia en el archivo adjunto",
                new FileEvidenceDTO("https://example.com/evidence"),
                TaskSubmissionStatus.PENDING,
                LocalDateTime.now(),
                null);
    }

    private TaskReviewDTO createReviewDTO() {
        return new TaskReviewDTO(30L, 20L, OTHER_MEMBER, TaskReviewResult.APPROVED, "Looks good", LocalDateTime.now());
    }

    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void submitTaskReturnsCreated() throws Exception {
        when(activityService.submitTask(eq(GROUP_ID), eq(ACTIVITY_ID), any(), eq(ACTIVITY_CREATOR)))
                .thenReturn(createSubmissionDTO());

        mockMvc.perform(post(SUBMISSIONS_URL)
                        .content("{\"comment\":\"Deje la evidencia en el archivo adjunto\","
                                + "\"evidence\":{\"type\":\"FILE\",\"url\":\"https://example.com/evidence\"}}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(20),
                        jsonPath("$.activityId").value(ACTIVITY_ID),
                        jsonPath("$.submittedByUsername").value(ACTIVITY_CREATOR),
                        jsonPath("$.comment").value("Deje la evidencia en el archivo adjunto"),
                        jsonPath("$.status").value("PENDING"));
    }

    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void submitTaskWithoutEvidenceReturnsBadRequest() throws Exception {
        mockMvc.perform(post(SUBMISSIONS_URL)
                        .content("{\"comment\":\"No attachment\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(activityService, never()).submitTask(any(), any(), any(), any());
    }

    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void submitTaskWithOversizedCommentReturnsBadRequest() throws Exception {
        String oversizedComment = "a".repeat(1001);
        String body = "{\"comment\":\"" + oversizedComment
                + "\",\"evidence\":{\"type\":\"FILE\",\"url\":\"https://example.com/evidence\"}}";

        mockMvc.perform(post(SUBMISSIONS_URL).content(body).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(activityService, never()).submitTask(any(), any(), any(), any());
    }

    @Test
    @WithMockUser(username = ACTIVITY_CREATOR)
    void listTaskSubmissionsReturnsOk() throws Exception {
        when(activityService.getSubmissionsByActivity(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR))
                .thenReturn(List.of(createSubmissionDTO()));

        mockMvc.perform(get(SUBMISSIONS_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].comment").value("Deje la evidencia en el archivo adjunto"),
                        jsonPath("$[0].evidence.url").value("https://example.com/evidence"),
                        jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void reviewSubmissionReturnsCreated() throws Exception {
        when(activityService.reviewSubmission(eq(GROUP_ID), eq(20L), any(), eq(OTHER_MEMBER)))
                .thenReturn(createReviewDTO());

        mockMvc.perform(post(REVIEW_URL)
                        .content("{\"result\":\"APPROVED\",\"comment\":\"Looks good\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.submissionId").value(20),
                        jsonPath("$.reviewerUsername").value(OTHER_MEMBER),
                        jsonPath("$.result").value("APPROVED"));
    }

    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void reviewSubmissionWithoutResultReturnsBadRequest() throws Exception {
        mockMvc.perform(post(REVIEW_URL)
                        .content("{\"comment\":\"Missing result\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(activityService, never()).reviewSubmission(any(), any(), any(), any());
    }

    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void reviewSubmissionWithoutPermissionReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("Reviewer role required"))
                .when(activityService)
                .reviewSubmission(eq(GROUP_ID), eq(20L), any(), eq(OTHER_MEMBER));

        mockMvc.perform(post(REVIEW_URL).content("{\"result\":\"APPROVED\"}").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void duplicateReviewReturnsConflict() throws Exception {
        doThrow(new ConflictException("You've already sent a review for this task submission."))
                .when(activityService)
                .reviewSubmission(eq(GROUP_ID), eq(20L), any(), eq(OTHER_MEMBER));

        mockMvc.perform(post(REVIEW_URL).content("{\"result\":\"APPROVED\"}").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = OTHER_MEMBER)
    void missingSubmissionReturnsNotFound() throws Exception {
        doThrow(new TaskSubmissionNotFoundException(20L))
                .when(activityService)
                .reviewSubmission(eq(GROUP_ID), eq(20L), any(), eq(OTHER_MEMBER));

        mockMvc.perform(post(REVIEW_URL).content("{\"result\":\"APPROVED\"}").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
