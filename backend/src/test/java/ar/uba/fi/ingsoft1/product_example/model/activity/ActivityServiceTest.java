package ar.uba.fi.ingsoft1.product_example.model.activity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.activity.strategy.AllReviewersApprovalStrategy;
import ar.uba.fi.ingsoft1.product_example.model.activity.strategy.ApprovalStrategyFactory;
import ar.uba.fi.ingsoft1.product_example.model.activity.strategy.OneReviewerApprovalStrategy;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.TaskSubmissionDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-49: Activities
 */
class ActivityServiceTest {
    private static final Long ACTIVITY_ID = 10L;
    private static final Long GROUP_ID = 1L;
    private static final String ACTIVITY_NAME = "Cook dinner";
    private static final String ACTIVITY_CREATOR = "user_1";
    private static final String GROUP_CREATOR = "user_2";
    private static final String OTHER_MEMBER = "user_3";

    private ActivityRepository activityRepository;
    private GroupService groupService;
    private UserService userService;
    private TaskSubmissionRepository submissionRepository;
    private TaskReviewRepository reviewRepository;
    private GroupMemberRepository groupMemberRepository;
    private ApprovalStrategyFactory approvalStrategyFactory;

    private ActivityService activityService;

    private Group group;
    private User activityCreator;

    @BeforeEach
    void setup() throws Exception {
        activityRepository = mock();
        groupService = mock();
        userService = mock();
        submissionRepository = mock();
        reviewRepository = mock();
        groupMemberRepository = mock();
        approvalStrategyFactory = mock();

        activityService = new ActivityServiceImpl(
                activityRepository,
                groupService,
                userService,
                submissionRepository,
                reviewRepository,
                groupMemberRepository,
                approvalStrategyFactory);

        group = new Group("group-01", GROUP_CREATOR);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        activityCreator = new User(ACTIVITY_CREATOR, "user_1", "user_1@test.com", "password", UserRole.USER);
        Mockito.when(groupService.requireMember(GROUP_ID, GROUP_CREATOR))
                .thenReturn(new GroupMember(group, GROUP_CREATOR, GroupRole.ADMIN));
        Mockito.when(groupService.requireMember(GROUP_ID, ACTIVITY_CREATOR))
                .thenReturn(new GroupMember(group, ACTIVITY_CREATOR, GroupRole.MEMBER));
        Mockito.when(groupService.requireMember(GROUP_ID, OTHER_MEMBER))
                .thenReturn(new GroupMember(group, OTHER_MEMBER, GroupRole.MEMBER));
    }

    /**
     * Creates activity belonging to the group:
     *
     * created by ACTIVITY_CREATOR.
     */
    private Activity createActivity(ActivityStatus status) {
        Activity activity = new Activity();
        activity.setName(ACTIVITY_NAME);
        activity.setStatus(status);
        activity.setGroup(group);
        activity.setCreatedBy(activityCreator);
        return activity;
    }

    /**
     * Builds a valid creation request. Optional fields are passed as null when not needed.
     */
    private ActivityCreateDTO createRequest(String name, String description, LocalDate deadline) {
        ActivityCreateDTO dto = new ActivityCreateDTO();
        dto.setName(name);
        dto.setDescription(description);
        dto.setDeadline(deadline);
        return dto;
    }

    /**
     * create() looks up the group and the user before building anything,
     * and maps whatever save() returns into the response DTO.
     */
    private void stubSuccessfulCreation() {
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(userService.findByUsername(ACTIVITY_CREATOR)).thenReturn(Optional.of(activityCreator));
        when(activityRepository.save(any(Activity.class))).thenAnswer(call -> call.getArgument(0));
    }

    /* ====== DELETION TESTS - SCRUM-56 ====== */
    /**
     * S-56 | "A completed activity cannot be deleted, neither by its creator nor
     * by the group's admin."
     *
     * Test: The creator tries to delete a COMPLETED activity.
     */
    @Test
    void deleteCompletedActivityFailsAndKeepsActivity() {
        // An already completed activity, created by the same user requesting the deletion
        Activity completedActivity = createActivity(ActivityStatus.COMPLETED);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(completedActivity));

        // Request must fail
        assertThrows(
                ActivityNotDeletableException.class,
                () -> activityService.delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR));

        // Activity must not have been deleted
        verify(activityRepository, never()).delete(completedActivity);
    }

    /**
     * S-56 | "A completed activity cannot be deleted, neither by its creator nor
     * by the group's admin."
     *
     * Test: The group creator tries to delete a COMPLETED activity. Being the admin
     * is not enough: the status check comes first.
     */
    @Test
    void deleteCompletedActivityByGroupCreatorFails() {
        Activity completedActivity = createActivity(ActivityStatus.COMPLETED);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(completedActivity));

        assertThrows(
                ActivityNotDeletableException.class,
                () -> activityService.delete(GROUP_ID, ACTIVITY_ID, GROUP_CREATOR));

        verify(activityRepository, never()).delete(completedActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: A group member that is neither the group creator nor the activity creator tries
     * to delete the activity and fails.
     */
    @Test
    void randomGroupMemberCannotDeleteActivity() {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        // Request must fail
        assertThrows(
                ActivityNotOwnedException.class, () -> activityService.delete(GROUP_ID, ACTIVITY_ID, OTHER_MEMBER));

        // Activity must not have been deleted
        verify(activityRepository, never()).delete(currentActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: The group creator deletes an activity created by someone else and succeeds.
     */
    @Test
    void groupCreatorCanDeleteActivity() throws Exception {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        activityService.delete(GROUP_ID, ACTIVITY_ID, GROUP_CREATOR);

        // Activity must have been deleted
        verify(activityRepository).delete(currentActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: The group creator deletes an activity created by someone else and succeeds.
     */
    @Test
    void activityCreatorCanDeleteOwnActivity() throws Exception {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        activityService.delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR);

        // Activity must have been deleted
        verify(activityRepository).delete(currentActivity);
    }

    /* ====== CREATION TESTS - SCRUM-48 ====== */

    /**
     * S-48 | "The user should be able to add a name to the activity, optionally a description
     * and a deadline"
     *
     * Test: The user is able to create an activity without a description.
     */
    @Test
    void activityCanBeCreatedWithoutDescription() throws Exception {
        // Creation of DTO with no description
        LocalDate deadline = LocalDate.now();
        ActivityCreateDTO request = createRequest(ACTIVITY_NAME, null, deadline);
        stubSuccessfulCreation();

        ActivityDTO created = activityService.create(GROUP_ID, request, ACTIVITY_CREATOR);

        // The missing description must stay empty and the rest must still be stored
        assertNull(created.getDescription());
        assertEquals(ACTIVITY_NAME, created.getName());
        assertEquals(deadline, created.getDeadline());
    }

    /**
     * S-48 | "The user should be able to add a name to the activity, optionally a
     * description and a deadline"
     *
     * Test: The user is able to create an activity without a deadline.
     */
    @Test
    void activityCanBeCreatedWithoutDeadline() throws Exception {
        ActivityCreateDTO request = createRequest(ACTIVITY_NAME, "Pasta", null);
        stubSuccessfulCreation();

        ActivityDTO created = activityService.create(GROUP_ID, request, ACTIVITY_CREATOR);

        assertNull(created.getDeadline());
        assertEquals(ACTIVITY_NAME, created.getName());
        assertEquals("Pasta", created.getDescription());
    }

    /**
     * S-48 | "Any user of the group should be able to create activities"
     *
     * Test: A member that did not create the group is still able to create activities.
     */
    @Test
    void groupMemberCanCreateActivity() throws Exception {
        ActivityCreateDTO request = createRequest(ACTIVITY_NAME, null, null);
        stubSuccessfulCreation();

        ActivityDTO created = activityService.create(GROUP_ID, request, ACTIVITY_CREATOR);

        assertEquals(ACTIVITY_CREATOR, created.getCreatedByUsername());
        verify(activityRepository).save(any(Activity.class));
    }

    @Test
    void nonMemberCannotCreateActivity() throws Exception {
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, OTHER_MEMBER))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                MissingPermissionsException.class,
                () -> activityService.create(GROUP_ID, createRequest(ACTIVITY_NAME, null, null), OTHER_MEMBER));

        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    void activityFromAnotherGroupCannotBeDeleted() {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        Group otherGroup = new Group("other-group", GROUP_CREATOR);
        ReflectionTestUtils.setField(otherGroup, "id", 2L);
        currentActivity.setGroup(otherGroup);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        assertThrows(
                ActivityNotFoundException.class, () -> activityService.delete(GROUP_ID, ACTIVITY_ID, ACTIVITY_CREATOR));

        verify(activityRepository, never()).delete(any(Activity.class));
    }

    /**
     * S-48 | "The activity's status should be updated and visible to the other
     * group members"
     *
     * Test: A newly created activity starts as ACTIVE and is not marked as predefined,
     * (was not seeded from the catalog).
     */
    @Test
    void newActivityStartsAsActiveAndNotPredefined() throws Exception {
        ActivityCreateDTO request = createRequest(ACTIVITY_NAME, null, null);
        stubSuccessfulCreation();

        ActivityDTO created = activityService.create(GROUP_ID, request, ACTIVITY_CREATOR);

        assertEquals(ActivityStatus.ACTIVE, created.getStatus());
        assertFalse(created.isPredefined());
    }

    /**
     * S-48 | "On confirmation, the activity must be persisted and published
     * within the group"
     *
     * Test: The stored activity is linked to the right group and to the user that
     * created it.
     */
    @Test
    void createdActivityIsLinkedToGroupAndCreator() throws Exception {
        ActivityCreateDTO request = createRequest(ACTIVITY_NAME, null, null);
        stubSuccessfulCreation();

        activityService.create(GROUP_ID, request, ACTIVITY_CREATOR);

        ArgumentCaptor<Activity> savedActivity = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(savedActivity.capture());

        assertEquals(group, savedActivity.getValue().getGroup());
        assertEquals(activityCreator, savedActivity.getValue().getCreatedBy());
        assertNotNull(savedActivity.getValue().getCreatedAt());
    }

    /* ====== LISTING TESTS - SCRUM-49 ====== */

    /**
     * S-49 | "The activity's status must be visible to the other group members"
     *
     * Test: The group activity list exposes the stored activities as DTOs, with the
     * fields other members need to see.
     */
    @Test
    void listByGroupReturnsGroupActivities() throws Exception {
        // Simulates a group with an active activity in the database
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(activityRepository.findByGroupId(GROUP_ID)).thenReturn(List.of(activity));

        List<ActivityDTO> activities = activityService.listByGroup(GROUP_ID, ACTIVITY_CREATOR);

        // Every stored activity must reach the caller, with no entity lost on the way
        assertEquals(1, activities.size());

        assertEquals(ACTIVITY_NAME, activities.get(0).getName());
        assertEquals(ActivityStatus.ACTIVE, activities.get(0).getStatus());
        assertEquals(ACTIVITY_CREATOR, activities.get(0).getCreatedByUsername());
    }

    /**
     * S-49 | "The activity's status must be visible to the other group members"
     *
     * Test: A group with no activities returns an empty list rather than null.
     */
    @Test
    void listByGroupReturnsEmptyListWhenGroupHasNoActivities() throws Exception {
        // Group with no activities
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(activityRepository.findByGroupId(GROUP_ID)).thenReturn(List.of());

        List<ActivityDTO> activities = activityService.listByGroup(GROUP_ID, ACTIVITY_CREATOR);

        assertNotNull(activities);
        assertTrue(activities.isEmpty());
    }

    /* ====== CATALOG TESTS - SCRUM-52 ====== */

    /**
     * S-52 | "The catalog activities must show at least a name and a description"
     *
     * Test: Every predefined activity in the catalog exposes a name and a description
     * and is flagged as predefined.
     */
    @Test
    void catalogActivitiesHaveNameAndDescription() {
        List<ActivityDTO> catalog = activityService.getCatalog();

        assertFalse(catalog.isEmpty());
        catalog.forEach(activity -> {
            assertNotNull(activity.getName());
            assertNotNull(activity.getDescription());
            assertTrue(activity.isPredefined());
        });
    }

    /**
     * S-52 | "A catalog of predefined activities must be available within the group"
     *
     * Test: Seeding a new group stores one activity per catalog entry.
     */
    @Test
    void catalogStoresOneActivityPerEntry() throws Exception {
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));

        activityService.seedCatalogForGroup(GROUP_ID);

        verify(activityRepository, times(ActivityCatalog.PREDEFINED.size())).save(any(Activity.class));
    }

    /* ====== SUBMISSION AND REVIEW TESTS ====== */

    @Test
    void submittingEvidenceStartsAsPending() throws Exception {
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        activity.setApprovalMode(ApprovalMode.ONE_REVIEWER);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(activity));
        when(userService.findByUsername(ACTIVITY_CREATOR)).thenReturn(Optional.of(activityCreator));
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(call -> call.getArgument(0));

        TaskSubmissionDTO submission = activityService.submitTask(
                GROUP_ID,
                ACTIVITY_ID,
                new TaskSubmissionCreateDTO(
                        "Deje la evidencia en el archivo adjunto",
                        new ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.FileEvidenceDTO(
                                "https://example.com/evidence")),
                ACTIVITY_CREATOR);

        assertEquals(TaskSubmissionStatus.PENDING, submission.status());
        assertEquals(ACTIVITY_CREATOR, submission.submittedByUsername());
        assertEquals("Deje la evidencia en el archivo adjunto", submission.comment());
        assertEquals("https://example.com/evidence", submission.evidence().url());
        verify(submissionRepository).save(any(TaskSubmission.class));
    }

    @Test
    void oneReviewerApprovalCompletesSubmissionAndActivity() throws Exception {
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        activity.setApprovalMode(ApprovalMode.ONE_REVIEWER);
        TaskSubmission submission = new TaskSubmission(activity, activityCreator, EvidenceType.FILE, "evidence", null);
        GroupMember reviewer = new GroupMember(group, OTHER_MEMBER, GroupRole.REVIEWER);

        when(groupService.requireReviewer(GROUP_ID, OTHER_MEMBER)).thenReturn(reviewer);
        when(submissionRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewerUsername(ACTIVITY_ID, OTHER_MEMBER))
                .thenReturn(false);
        when(reviewRepository.save(any(TaskReview.class))).thenAnswer(call -> call.getArgument(0));
        when(groupMemberRepository.findByGroupIdAndRoleIn(eq(GROUP_ID), any())).thenReturn(List.of(reviewer));
        when(approvalStrategyFactory.getStrategy(ApprovalMode.ONE_REVIEWER))
                .thenReturn(new OneReviewerApprovalStrategy());

        activityService.reviewSubmission(
                GROUP_ID, ACTIVITY_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), OTHER_MEMBER);

        assertEquals(TaskSubmissionStatus.APPROVED, submission.getStatus());
        assertNotNull(submission.getCompletedAt());
        assertEquals(ActivityStatus.COMPLETED, activity.getStatus());
        verify(submissionRepository).save(submission);
    }

    @Test
    void allReviewersApprovalRemainsPendingUntilEveryReviewerApproves() throws Exception {
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        activity.setApprovalMode(ApprovalMode.ALL_REVIEWERS);
        TaskSubmission submission = new TaskSubmission(activity, activityCreator, EvidenceType.FILE, "evidence", null);
        GroupMember firstReviewer = new GroupMember(group, OTHER_MEMBER, GroupRole.REVIEWER);
        GroupMember secondReviewer = new GroupMember(group, "user_4", GroupRole.REVIEWER);
        when(submissionRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.save(any(TaskReview.class))).thenAnswer(call -> call.getArgument(0));
        when(groupMemberRepository.findByGroupIdAndRoleIn(eq(GROUP_ID), any()))
                .thenReturn(List.of(firstReviewer, secondReviewer));
        when(approvalStrategyFactory.getStrategy(ApprovalMode.ALL_REVIEWERS))
                .thenReturn(new AllReviewersApprovalStrategy());

        when(groupService.requireReviewer(GROUP_ID, OTHER_MEMBER)).thenReturn(firstReviewer);
        when(reviewRepository.existsBySubmissionIdAndReviewerUsername(ACTIVITY_ID, OTHER_MEMBER))
                .thenReturn(false);

        activityService.reviewSubmission(
                GROUP_ID, ACTIVITY_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, null), OTHER_MEMBER);

        assertEquals(TaskSubmissionStatus.PENDING, submission.getStatus());
        assertNull(submission.getCompletedAt());
        assertEquals(ActivityStatus.ACTIVE, activity.getStatus());

        when(groupService.requireReviewer(GROUP_ID, "user_4")).thenReturn(secondReviewer);
        when(reviewRepository.existsBySubmissionIdAndReviewerUsername(ACTIVITY_ID, "user_4"))
                .thenReturn(false);

        activityService.reviewSubmission(
                GROUP_ID, ACTIVITY_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, null), "user_4");

        assertEquals(TaskSubmissionStatus.APPROVED, submission.getStatus());
        assertNotNull(submission.getCompletedAt());
        assertEquals(ActivityStatus.COMPLETED, activity.getStatus());
    }

    @Test
    void rejectedReviewRejectsSubmissionWithoutCompletingActivity() throws Exception {
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        TaskSubmission submission = new TaskSubmission(activity, activityCreator, EvidenceType.FILE, "evidence", null);
        GroupMember reviewer = new GroupMember(group, OTHER_MEMBER, GroupRole.REVIEWER);

        when(groupService.requireReviewer(GROUP_ID, OTHER_MEMBER)).thenReturn(reviewer);
        when(submissionRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewerUsername(ACTIVITY_ID, OTHER_MEMBER))
                .thenReturn(false);
        when(reviewRepository.save(any(TaskReview.class))).thenAnswer(call -> call.getArgument(0));
        when(groupMemberRepository.findByGroupIdAndRoleIn(eq(GROUP_ID), any())).thenReturn(List.of(reviewer));
        when(approvalStrategyFactory.getStrategy(ApprovalMode.ONE_REVIEWER))
                .thenReturn(new OneReviewerApprovalStrategy());

        activityService.reviewSubmission(
                GROUP_ID,
                ACTIVITY_ID,
                new TaskReviewCreateDTO(TaskReviewResult.REJECTED, "Evidence is insufficient"),
                OTHER_MEMBER);

        assertEquals(TaskSubmissionStatus.REJECTED, submission.getStatus());
        assertNull(submission.getCompletedAt());
        assertEquals(ActivityStatus.ACTIVE, activity.getStatus());
    }

    @Test
    void nonReviewerCannotReviewSubmission() throws Exception {
        when(groupService.requireReviewer(GROUP_ID, OTHER_MEMBER))
                .thenThrow(new InsufficientGroupPermissionsException("Reviewer role required"));

        assertThrows(
                MissingPermissionsException.class,
                () -> activityService.reviewSubmission(
                        GROUP_ID, ACTIVITY_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, null), OTHER_MEMBER));

        verify(submissionRepository, never()).findById(ACTIVITY_ID);
        verify(reviewRepository, never()).save(any(TaskReview.class));
    }

    @Test
    void submitterCannotReviewOwnSubmission() throws Exception {
        GroupMember reviewer = new GroupMember(group, ACTIVITY_CREATOR, GroupRole.REVIEWER);
        TaskSubmission submission =
                new TaskSubmission(groupActivity(), activityCreator, EvidenceType.FILE, "evidence", null);

        when(groupService.requireReviewer(GROUP_ID, ACTIVITY_CREATOR)).thenReturn(reviewer);
        when(submissionRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(submission));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> activityService.reviewSubmission(
                        GROUP_ID,
                        ACTIVITY_ID,
                        new TaskReviewCreateDTO(TaskReviewResult.APPROVED, null),
                        ACTIVITY_CREATOR));

        verify(reviewRepository, never()).existsBySubmissionIdAndReviewerUsername(any(), any());
        verify(reviewRepository, never()).save(any(TaskReview.class));
    }

    @Test
    void reviewerCannotReviewSameSubmissionTwice() throws Exception {
        TaskSubmission submission = new TaskSubmission(
                createActivity(ActivityStatus.ACTIVE), activityCreator, EvidenceType.FILE, "evidence", null);
        GroupMember reviewer = new GroupMember(group, OTHER_MEMBER, GroupRole.REVIEWER);

        when(groupService.requireReviewer(GROUP_ID, OTHER_MEMBER)).thenReturn(reviewer);
        when(submissionRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewerUsername(ACTIVITY_ID, OTHER_MEMBER))
                .thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> activityService.reviewSubmission(
                        GROUP_ID, ACTIVITY_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, null), OTHER_MEMBER));

        verify(reviewRepository, never()).save(any(TaskReview.class));
    }

    private Activity groupActivity() {
        Activity activity = createActivity(ActivityStatus.ACTIVE);
        activity.setApprovalMode(ApprovalMode.ONE_REVIEWER);
        return activity;
    }
}
