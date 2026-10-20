package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskEvidenceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskParticipantDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class TaskServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long TASK_ID = 10L;
    private static final Long SUBMISSION_ID = 20L;
    private static final Long CREATOR = 1L;
    private static final Long REVIEWER = 3L;

    private TaskRepository taskRepository;
    private GroupRepository groupRepository;
    private GroupServiceImpl groupService;
    private TaskSubmissionRepository submissionRepository;
    private TaskReviewRepository reviewRepository;
    private GroupMemberRepository groupMemberRepository;
    private TaskValuationRepository taskValuationRepository;
    private HistoricalTaskValuationRepository historicalTaskValuationRepository;
    private TaskParticipantRepository taskParticipantRepository;
    private Group group;
    private GroupMember creator;
    private GroupMember reviewer;
    private GroupCategory category;
    private Task task;
    private TaskServiceImpl taskService;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() throws Exception {
        taskRepository = mock();
        groupRepository = mock();
        groupService = mock();
        submissionRepository = mock();
        reviewRepository = mock();
        groupMemberRepository = mock();
        userService = mock();
        taskValuationRepository = mock();
        historicalTaskValuationRepository = mock();
        taskParticipantRepository = mock();
        var creatorUser = new ar.uba.fi.ingsoft1.product_example.model.user.User(
                "user_1",
                "Creator",
                "creator@example.com",
                "password",
                ar.uba.fi.ingsoft1.product_example.model.user.UserRole.USER);
        var reviewerUser = new ar.uba.fi.ingsoft1.product_example.model.user.User(
                "user_3",
                "Reviewer",
                "reviewer@example.com",
                "password",
                ar.uba.fi.ingsoft1.product_example.model.user.UserRole.USER);
        ReflectionTestUtils.setField(creatorUser, "id", CREATOR);
        ReflectionTestUtils.setField(reviewerUser, "id", REVIEWER);
        when(userService.findById(CREATOR)).thenReturn(creatorUser);
        when(userService.findById(REVIEWER)).thenReturn(reviewerUser);
        taskService = new TaskServiceImpl(
                taskRepository,
                groupRepository,
                groupService,
                submissionRepository,
                reviewRepository,
                groupMemberRepository,
                taskValuationRepository,
                historicalTaskValuationRepository,
                taskParticipantRepository);

        group = new Group("group-01", creatorUser);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        creator = group.addMember(creatorUser, GroupRole.MEMBER);
        reviewer = group.addMember(reviewerUser, GroupRole.REVIEWER);
        ReflectionTestUtils.setField(creator, "id", 11L);
        ReflectionTestUtils.setField(reviewer, "id", 13L);
        category = group.addCategory("Household");
        category.setCooldown(Duration.ofDays(1));
        category.setMaxSubmissions(1);
        final var initialValue = 10L;
        task = new Task(
                group,
                category,
                creator,
                "Cook dinner",
                1,
                1,
                new Date(System.currentTimeMillis() + 86_400_000),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                initialValue);
        ReflectionTestUtils.setField(task, "id", TASK_ID);
    }

    @Test
    void createsTaskForGroupMember() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task savedTask = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedTask, "id", TASK_ID);
            return savedTask;
        });
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));

        var result = taskService.createTaskWithUser(
                GROUP_ID,
                CREATOR,
                new CreateTaskDTO(
                        "Clean kitchen",
                        1,
                        null,
                        new Date(System.currentTimeMillis() + 86_400_000),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        EvidenceType.NONE,
                        "Household",
                        10L));

        assertEquals("Clean kitchen", result.title());
        assertEquals(1, result.maxParticipants());
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void createsTaskFailsWhenCategoryDoesNotExist() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);

        assertThrows(
                NoSuchEntityException.class,
                () -> taskService.createTaskWithUser(
                        GROUP_ID,
                        CREATOR,
                        new CreateTaskDTO(
                                "Clean kitchen",
                                1,
                                null,
                                new Date(System.currentTimeMillis() + 86_400_000),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                EvidenceType.NONE,
                                "Missing",
                                10L)));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void assignsGroupMemberWhenCapacityIsAvailable() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var assigned = taskService.assignParticipantWithUser(TASK_ID, null, REVIEWER);

        assertEquals(
                List.of(creator.getUsername(), reviewer.getUsername()),
                assigned.participants().stream()
                        .map(TaskParticipantDTO::username)
                        .toList());
        verify(taskRepository).save(task);
    }

    @Test
    void onlyCreatorCanAssignAnotherParticipant() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        var anotherMember = new GroupMember(group, "other_member", GroupRole.MEMBER);
        group.getMembers().add(anotherMember);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.assignParticipantWithUser(TASK_ID, anotherMember.getUsername(), REVIEWER));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void creatorCanAssignAnotherParticipant() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var assigned = taskService.assignParticipantWithUser(TASK_ID, reviewer.getUsername(), CREATOR);

        assertEquals(
                List.of(creator.getUsername(), reviewer.getUsername()),
                assigned.participants().stream()
                        .map(TaskParticipantDTO::username)
                        .toList());
        verify(taskRepository).save(task);
    }

    @Test
    void rejectsAssignmentWhenCapacityIsFull() throws Exception {
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        assertThrows(ConflictException.class, () -> taskService.assignParticipantWithUser(TASK_ID, null, REVIEWER));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void rejectsAssignmentDuringCategoryCooldownAndReportsRemainingTime() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        var previousAssignment = new TaskParticipant(task, reviewer);
        ReflectionTestUtils.setField(
                previousAssignment, "assignedAt", Instant.now().minus(Duration.ofHours(23)));
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));
        when(taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                        reviewer, category))
                .thenReturn(Optional.of(previousAssignment));

        var error = assertThrows(
                ConflictException.class, () -> taskService.assignParticipantWithUser(TASK_ID, null, REVIEWER));

        assertTrue(error.getMessage().contains("hour"));
        assertTrue(error.getMessage().contains("join another activity"));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void rejectsCreatorAssignmentOfAnotherMemberDuringTheirCategoryCooldown() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        var previousAssignment = new TaskParticipant(task, reviewer);
        ReflectionTestUtils.setField(
                previousAssignment, "assignedAt", Instant.now().minus(Duration.ofHours(23)));
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));
        when(taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                        reviewer, category))
                .thenReturn(Optional.of(previousAssignment));

        var error = assertThrows(
                ConflictException.class,
                () -> taskService.assignParticipantWithUser(TASK_ID, reviewer.getUsername(), CREATOR));

        assertTrue(error.getMessage().contains("hour"));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void updatesAllMutableTaskFields() throws Exception {
        Date newDueDate = new Date(System.currentTimeMillis() + 172_800_000);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        var updated = taskService.updateTaskWithUser(
                TASK_ID,
                new ModifyTaskDTO(
                        Optional.of("Updated title"),
                        Optional.of(2),
                        Optional.of(newDueDate),
                        Optional.of(ApprovalMethod.NO_APPROVAL_NEEDED),
                        Optional.of(TaskPriority.HIGH),
                        Optional.of(EvidenceType.DOCUMENT),
                        Optional.of("Other")),
                CREATOR);

        verify(groupService).requireAdmin(GROUP_ID, CREATOR);
        verify(taskRepository).save(task);
        assertEquals("Updated title", updated.title());
        assertEquals(2, updated.maxMembersPerSubmission());
        assertEquals(newDueDate, updated.dueDate());
        assertEquals(TaskPriority.HIGH, updated.priority());
        assertEquals(EvidenceType.DOCUMENT, updated.evidenceType());
    }

    @Test
    void seedsEightPredefinedTasks() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        taskService.seedTasksForGroup(GROUP_ID, CREATOR);

        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(taskRepository).saveAll(captor.capture());
        assertEquals(8, captor.getValue().size());
    }

    @Test
    void filtersTasksByAllSupportedFields() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findAllByGroupAndDeletedAtIsNull(group)).thenReturn(List.of(task));
        Instant dueDate = task.getDueDate().toInstant();
        TaskFilterDTO filter = new TaskFilterDTO(
                Optional.of("cook"),
                Optional.of("Household"),
                Optional.empty(),
                Optional.of(TaskPriority.MEDIUM),
                Optional.of(ApprovalMethod.ONE_REVIEWER_APPROVED),
                Optional.of(EvidenceType.IMAGE),
                Optional.of(dueDate.minusSeconds(1)),
                Optional.of(dueDate.plusSeconds(1)));

        var result = taskService.getTasksForGroupWithUser(GROUP_ID, filter, CREATOR);

        assertEquals(1, result.size());
        assertEquals(TASK_ID, result.getFirst().taskId());
    }

    @Test
    void deletesTaskUsingSoftDelete() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        taskService.deleteTask(TASK_ID);

        assertNotNull(task.getDeletedAt());
        verify(taskRepository).save(task);
    }

    @Test
    void nonAdminCannotDeleteTask() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        Mockito.doThrow(new MissingPermissionsException("Administrator role required"))
                .when(groupService)
                .requireAdmin(GROUP_ID, CREATOR);

        assertThrows(MissingPermissionsException.class, () -> taskService.deleteTaskWithUser(TASK_ID, CREATOR));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void submissionIsAssociatedWithTaskAndGroupMember() throws Exception {
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = taskService.submitTaskWithUser(
                TASK_ID,
                new TaskSubmissionCreateDTO(
                        "Done", new TaskEvidenceDTO(EvidenceType.IMAGE, "https://example.com/evidence")),
                CREATOR);

        assertEquals(TASK_ID, result.taskId());
        assertEquals("user_1", result.submittedByUsername());
        verify(submissionRepository).save(any(TaskSubmission.class));
    }

    @Test
    void distributesActivityPointsEquallyWhenSubmissionIsApprovedAutomatically() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        taskService.submitTaskWithUser(
                TASK_ID,
                new TaskSubmissionCreateDTO(
                        "Done", new TaskEvidenceDTO(EvidenceType.IMAGE, "https://example.com/evidence")),
                CREATOR);

        assertEquals(
                List.of(5L, 5L),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        assertTrue(task.isPointsDistributed());
        verify(taskRepository).save(task);
    }

    @Test
    void distributesRemainderInAssignmentOrder() {
        ReflectionTestUtils.setField(task, "maxParticipants", 3);
        var anotherMember = new GroupMember(group, "another_member", GroupRole.MEMBER);
        assertTrue(task.addParticipant(reviewer));
        assertTrue(task.addParticipant(anotherMember));

        assertTrue(task.distributePoints());

        assertEquals(
                List.of(4L, 3L, 3L),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        org.junit.jupiter.api.Assertions.assertFalse(task.distributePoints());
    }

    @Test
    void rejectsSubmissionWhenActivityParticipantLimitHasBeenExceeded() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        ReflectionTestUtils.setField(task, "maxParticipants", 1);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));

        var error = assertThrows(
                ConflictException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID,
                        new TaskSubmissionCreateDTO(
                                "Done", new TaskEvidenceDTO(EvidenceType.IMAGE, "https://example.com/evidence")),
                        CREATOR));

        assertTrue(error.getMessage().contains("participant limit"));
        assertTrue(error.getMessage().contains("Evidence was not saved"));
        verify(submissionRepository, never()).save(any(TaskSubmission.class));
    }

    @Test
    void listsSubmissionsUsingTaskGroupForAuthorization() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.findByTaskId(TASK_ID)).thenReturn(List.of());

        var result = taskService.getSubmissionsByTask(TASK_ID, CREATOR);

        assertEquals(List.of(), result);
        verify(groupService).requireMember(GROUP_ID, CREATOR);
    }

    @Test
    void reviewRejectsSubmissionByItsOwnCreator() throws Exception {
        when(groupService.requireReviewer(GROUP_ID, CREATOR)).thenReturn(creator);
        TaskSubmission submission =
                new TaskSubmission(task, creator, EvidenceType.IMAGE, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID,
                        new TaskReviewCreateDTO(
                                ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult.APPROVED,
                                "Looks good"),
                        CREATOR));
    }

    @Test
    void reviewerCanApproveSubmission() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        TaskSubmission submission =
                new TaskSubmission(task, creator, EvidenceType.IMAGE, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewer_UserId(SUBMISSION_ID, REVIEWER))
                .thenReturn(false);
        when(reviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(groupMemberRepository.findByGroupIdAndRoleIn(eq(GROUP_ID), any())).thenReturn(List.of(reviewer));
        when(submissionRepository.save(submission)).thenReturn(submission);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        var result = taskService.reviewSubmission(
                SUBMISSION_ID,
                new TaskReviewCreateDTO(
                        ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult.APPROVED, "Looks good"),
                REVIEWER);

        assertEquals("user_3", result.reviewerUsername());
        assertEquals(
                List.of(5L, 5L),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        verify(reviewRepository).save(any());
        verify(taskRepository).save(task);
    }
}
