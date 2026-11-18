package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionApprovedEvent;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionReviewRequestedEvent;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.HistoricalTaskValuation;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.services.repositories.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class TaskServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long TASK_ID = 10L;
    private static final Long SUBMISSION_ID = 20L;
    private static final Long CREATOR = 1L;
    private static final Long REVIEWER = 3L;
    private static final long INITIAL_VALUATION = 10L;
    private static final Duration DEFAULT_POINTS_VALIDITY = Duration.ofDays(30);

    /** A moment in which the voting period of a task is open. */
    private static final Instant VOTING_OPEN = Instant.parse("2026-01-01T10:30:00Z");

    /** A moment in which the voting period of a task is closed (last five minutes of the hour). */
    private static final Instant VOTING_CLOSED = Instant.parse("2026-01-01T10:56:00Z");

    private TaskRepository taskRepository;
    private GroupRepository groupRepository;
    private GroupService groupService;
    private TaskSubmissionRepository submissionRepository;
    private TaskReviewRepository reviewRepository;
    private GroupMemberRepository groupMemberRepository;
    private TaskValuationRepository taskValuationRepository;
    private HistoricalTaskValuationRepository historicalTaskValuationRepository;
    private FileService fileService;
    private TaskParticipantRepository taskParticipantRepository;
    private BonusRuleRepository bonusRuleRepository;
    private Group group;
    private GroupMember creator;
    private GroupMember reviewer;
    private GroupCategory category;
    private Task task;
    private TaskServiceImpl taskService;
    private TaskManagementService taskManagementService;
    private TaskPointsService taskPointsService;
    private TaskValuationService taskValuationService;
    private ApplicationEventPublisher eventPublisher;

    @BeforeEach
    void setUp() throws Exception {
        taskRepository = mock();
        groupRepository = mock();
        groupService = mock();
        submissionRepository = mock();
        reviewRepository = mock();
        groupMemberRepository = mock();
        fileService = mock();
        UserServiceImpl userService = mock();
        PointMovementService pointMovementService = mock();
        taskValuationRepository = mock();
        historicalTaskValuationRepository = mock();
        taskParticipantRepository = mock();
        bonusRuleRepository = mock();
        eventPublisher = mock();
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(anyLong())).thenReturn(List.of());
        var creatorUser = new ar.uba.fi.ingsoft1.product_example.model.user.User(
                "user_1",
                "Creator",
                "creator@example.com",
                "password",
                ar.uba.fi.ingsoft1.product_example.model.user.UserRole.USER,
                null);
        var reviewerUser = new ar.uba.fi.ingsoft1.product_example.model.user.User(
                "user_3",
                "Reviewer",
                "reviewer@example.com",
                "password",
                ar.uba.fi.ingsoft1.product_example.model.user.UserRole.USER,
                null);
        ReflectionTestUtils.setField(creatorUser, "id", CREATOR);
        ReflectionTestUtils.setField(reviewerUser, "id", REVIEWER);
        when(userService.findById(CREATOR)).thenReturn(creatorUser);
        when(userService.findById(REVIEWER)).thenReturn(reviewerUser);
        TaskBonusService taskBonusService = new TaskBonusService(bonusRuleRepository);
        TaskDtoAssembler taskDtoAssembler = new TaskDtoAssembler(taskBonusService);
        TaskEvidenceService taskEvidenceService = new TaskEvidenceService(fileService);
        taskPointsService = new TaskPointsService(
                taskRepository, taskBonusService, new PointsValidityPolicy(DEFAULT_POINTS_VALIDITY), mock());
        taskValuationService = new TaskValuationService(
                taskRepository, taskValuationRepository, historicalTaskValuationRepository, groupService);
        TaskParticipationService taskParticipationService = new TaskParticipationService(
                taskRepository, groupService, groupMemberRepository, taskParticipantRepository, taskDtoAssembler);
        TaskSubmissionService taskSubmissionService = new TaskSubmissionService(
                taskRepository,
                submissionRepository,
                groupService,
                taskEvidenceService,
                taskPointsService,
                eventPublisher);
        TaskAppealService taskAppealService =
                new TaskAppealService(submissionRepository, groupService, taskEvidenceService, eventPublisher);
        TaskReviewService taskReviewService = new TaskReviewService(
                submissionRepository, reviewRepository, groupService, taskPointsService, eventPublisher);
        taskManagementService = new TaskManagementService(
                taskRepository,
                groupRepository,
                groupService,
                groupMemberRepository,
                taskParticipationService,
                taskBonusService,
                taskDtoAssembler);
        taskService = new TaskServiceImpl(
                taskManagementService,
                taskParticipationService,
                taskSubmissionService,
                taskAppealService,
                taskReviewService,
                taskValuationService);

        group = new Group("group-01", creatorUser);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        creator = group.addMember(creatorUser, GroupRole.ADMIN);
        reviewer = group.addMember(reviewerUser, GroupRole.REVIEWER);
        ReflectionTestUtils.setField(creator, "id", 11L);
        ReflectionTestUtils.setField(reviewer, "id", 13L);
        category = group.addCategory("Household");
        category.setCooldown(Duration.ofDays(1));
        category.setMaxSubmissions(1);
        task = new Task(
                group,
                category,
                creator,
                "Cook dinner",
                1,
                1,
                ArgentinaTime.dateAtEndOfDay(LocalDate.now().plusDays(1)),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                INITIAL_VALUATION);
        ReflectionTestUtils.setField(task, "id", TASK_ID);
        assertTrue(task.addParticipant(creator));
    }

    @Test
    void createsTaskForGroupAdmin() throws Exception {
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
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        List.of()));

        assertEquals("Clean kitchen", result.title());
        assertEquals(1, result.maxParticipants());
        assertEquals(10, result.averageValuation());
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void rejectsNoApprovalTaskCreationByNonAdmin() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.createTaskWithUser(
                        GROUP_ID,
                        REVIEWER,
                        new CreateTaskDTO(
                                "Clean kitchen",
                                1,
                                null,
                                LocalDate.now().plusDays(1),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                List.of(),
                                false,
                                "Household",
                                10L,
                                List.of())));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void allowsNoApprovalTaskCreationByAdmin() throws Exception {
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
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        List.of()));

        assertEquals(ApprovalMethod.NO_APPROVAL_NEEDED, result.approvalMethod());
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void memberCanCreateTaskWhenApprovalIsRequired() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task savedTask = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedTask, "id", TASK_ID);
            return savedTask;
        });
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var result = taskService.createTaskWithUser(
                GROUP_ID,
                REVIEWER,
                new CreateTaskDTO(
                        "Clean kitchen",
                        1,
                        null,
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.ONE_REVIEWER_APPROVED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        List.of()));

        assertEquals(ApprovalMethod.ONE_REVIEWER_APPROVED, result.approvalMethod());
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void createsTaskWithDefaultInitialValueWhenOmitted() throws Exception {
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
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        null,
                        List.of()));

        assertEquals(5, result.averageValuation());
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
                                LocalDate.now().plusDays(1),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                List.of(),
                                false,
                                "Missing",
                                10L,
                                List.of())));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void createsTaskWithoutParticipantsWhenNoneSelected() throws Exception {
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
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        null));

        assertEquals(List.of(), result.participants());
        assertEquals(1, result.maxParticipants());
        verify(taskParticipantRepository, never())
                .findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(any(), any());
    }

    @Test
    void createsTaskWithSelectedParticipants() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task savedTask = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedTask, "id", TASK_ID);
            return savedTask;
        });
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, creator.getUser().getUsername()))
                .thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, reviewer.getUser().getUsername()))
                .thenReturn(Optional.of(reviewer));
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var result = taskService.createTaskWithUser(
                GROUP_ID,
                CREATOR,
                new CreateTaskDTO(
                        "Clean kitchen",
                        1,
                        2,
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        List.of(
                                creator.getUser().getUsername(),
                                reviewer.getUser().getUsername())));

        assertEquals(
                List.of(creator.getUser().getUsername(), reviewer.getUser().getUsername()),
                result.participants().stream().map(TaskParticipantDTO::username).toList());
        assertEquals(
                List.of("Creator", "Reviewer"),
                result.participants().stream()
                        .map(TaskParticipantDTO::displayName)
                        .toList());
        assertEquals(2, result.maxParticipants());
    }

    @Test
    void defaultsMaxParticipantsToSelectedParticipantsWhenOmitted() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task savedTask = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedTask, "id", TASK_ID);
            return savedTask;
        });
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, creator.getUser().getUsername()))
                .thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, reviewer.getUser().getUsername()))
                .thenReturn(Optional.of(reviewer));
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var result = taskService.createTaskWithUser(
                GROUP_ID,
                CREATOR,
                new CreateTaskDTO(
                        "Clean kitchen",
                        1,
                        null,
                        LocalDate.now().plusDays(1),
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.LOW,
                        List.of(),
                        false,
                        "Household",
                        10L,
                        List.of(
                                creator.getUser().getUsername(),
                                reviewer.getUser().getUsername())));

        assertEquals(2, result.maxParticipants());
    }

    @Test
    void rejectsTaskCreationWhenSelectedParticipantsExceedCapacity() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));

        assertThrows(
                ConflictException.class,
                () -> taskService.createTaskWithUser(
                        GROUP_ID,
                        CREATOR,
                        new CreateTaskDTO(
                                "Clean kitchen",
                                1,
                                1,
                                LocalDate.now().plusDays(1),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                List.of(),
                                false,
                                "Household",
                                10L,
                                List.of(
                                        creator.getUser().getUsername(),
                                        reviewer.getUser().getUsername()))));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void rejectsTaskCreationWhenSelectedParticipantDoesNotBelongToGroup() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "outsider"))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchEntityException.class,
                () -> taskService.createTaskWithUser(
                        GROUP_ID,
                        CREATOR,
                        new CreateTaskDTO(
                                "Clean kitchen",
                                1,
                                1,
                                LocalDate.now().plusDays(1),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                List.of(),
                                false,
                                "Household",
                                10L,
                                List.of("outsider"))));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void rejectsTaskCreationWhenSelectedParticipantIsInCategoryCooldown() throws Exception {
        var previousAssignment = new TaskParticipant(task, reviewer);
        ReflectionTestUtils.setField(
                previousAssignment, "assignedAt", Instant.now().minus(Duration.ofHours(23)));
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByIdForUpdate(creator.getId())).thenReturn(Optional.of(creator));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, reviewer.getUser().getUsername()))
                .thenReturn(Optional.of(reviewer));
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));
        when(taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                        reviewer, category))
                .thenReturn(Optional.of(previousAssignment));

        assertThrows(
                ConflictException.class,
                () -> taskService.createTaskWithUser(
                        GROUP_ID,
                        CREATOR,
                        new CreateTaskDTO(
                                "Clean kitchen",
                                1,
                                1,
                                LocalDate.now().plusDays(1),
                                ApprovalMethod.NO_APPROVAL_NEEDED,
                                TaskPriority.LOW,
                                List.of(),
                                false,
                                "Household",
                                10L,
                                List.of(reviewer.getUser().getUsername()))));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void memberCanJoinTaskCreatedWithoutParticipants() throws Exception {
        var openTask = createTask("Open task", LocalDate.now().plusDays(1));
        ReflectionTestUtils.setField(openTask, "id", TASK_ID);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(openTask));
        when(taskRepository.save(openTask)).thenReturn(openTask);
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var assigned = taskService.assignParticipantWithUser(TASK_ID, null, REVIEWER);

        assertEquals(
                List.of(reviewer.getUser().getUsername()),
                assigned.participants().stream()
                        .map(TaskParticipantDTO::username)
                        .toList());
        verify(taskRepository).save(openTask);
    }

    @Test
    void rejectsSubmissionWhenTaskHasNoParticipants() throws Exception {
        var openTask = createTask("Open task", LocalDate.now().plusDays(1));
        ReflectionTestUtils.setField(openTask, "id", TASK_ID);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(openTask));
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var error = assertThrows(
                ConflictException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR));

        assertTrue(error.getMessage().contains("no participants"));
        verify(submissionRepository, never()).save(any(TaskSubmission.class));
        verify(fileService, never()).storeFile(any(), any(), any());
    }

    @Test
    void rejectsSubmissionWhenSubmitterIsNotAParticipant() throws Exception {
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), REVIEWER));

        verify(submissionRepository, never()).save(any(TaskSubmission.class));
        verify(fileService, never()).storeFile(any(), any(), any());
    }

    @Test
    void distributingPointsWithoutParticipantsThrowsConflict() throws Exception {
        var openTask = createTask("Open task", LocalDate.now().plusDays(1));
        openTask.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        TaskSubmission submission = new TaskSubmission(openTask, creator, null, "Done");

        assertThrows(ConflictException.class, () -> taskPointsService.distributePointsIfApproved(submission));
        verify(taskRepository, never()).save(openTask);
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
                List.of(creator.getUser().getUsername(), reviewer.getUser().getUsername()),
                assigned.participants().stream()
                        .map(TaskParticipantDTO::username)
                        .toList());
        verify(taskRepository).save(task);
    }

    @Test
    void onlyCreatorCanAssignAnotherParticipant() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        var otherUser = new User("other_member", "Other Member", "other@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        var anotherMember = group.addMember(otherUser, GroupRole.MEMBER);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.assignParticipantWithUser(
                        TASK_ID, anotherMember.getUser().getUsername(), REVIEWER));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void creatorCanAssignAnotherParticipant() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        when(taskRepository.findByIdForUpdate(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, reviewer.getUser().getUsername()))
                .thenReturn(Optional.of(reviewer));
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));

        var assigned = taskService.assignParticipantWithUser(
                TASK_ID, reviewer.getUser().getUsername(), CREATOR);

        assertEquals(
                List.of(creator.getUser().getUsername(), reviewer.getUser().getUsername()),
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
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(
                        GROUP_ID, reviewer.getUser().getUsername()))
                .thenReturn(Optional.of(reviewer));
        when(groupMemberRepository.findByIdForUpdate(reviewer.getId())).thenReturn(Optional.of(reviewer));
        when(taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                        reviewer, category))
                .thenReturn(Optional.of(previousAssignment));

        var error = assertThrows(
                ConflictException.class,
                () -> taskService.assignParticipantWithUser(
                        TASK_ID, reviewer.getUser().getUsername(), CREATOR));

        assertTrue(error.getMessage().contains("hour"));
        verify(taskRepository, never()).save(task);
    }

    @Test
    void updatesAllMutableTaskFields() throws Exception {
        LocalDate newDueDate = LocalDate.now().plusDays(2);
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
                        Optional.of(List.of(EvidenceType.DOCUMENT)),
                        Optional.of(true),
                        Optional.of("Other")),
                CREATOR);

        verify(groupService).requireAdmin(GROUP_ID, CREATOR);
        verify(taskRepository).save(task);
        assertEquals("Updated title", updated.title());
        assertEquals(2, updated.maxMembersPerSubmission());
        assertEquals(newDueDate, updated.dueDate());
        assertEquals(TaskPriority.HIGH, updated.priority());
        assertEquals(List.of(EvidenceType.DOCUMENT), updated.evidenceTypes());
        assertTrue(updated.evidenceRequired());
    }

    @Test
    void seedsTwoPredefinedTasks() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(taskRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        taskService.seedTasksForGroup(GROUP_ID, CREATOR);

        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(taskRepository).saveAll(captor.capture());
        assertEquals(2, captor.getValue().size());
        assertNotNull(((Task) captor.getValue().getFirst()).getDueDate());
    }

    @Test
    void filtersTasksByAllSupportedFields() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findAllByGroupAndDeletedAtIsNull(group)).thenReturn(List.of(task));
        LocalDate dueDate = ArgentinaTime.toLocalDate(task.getDueDate().toInstant());
        TaskFilterDTO filter = new TaskFilterDTO(
                Optional.of("cook"),
                Optional.of("Household"),
                Optional.empty(),
                Optional.of(TaskPriority.MEDIUM),
                Optional.of(ApprovalMethod.ONE_REVIEWER_APPROVED),
                Optional.of(EvidenceType.IMAGE),
                Optional.of(dueDate.minusDays(1)),
                Optional.of(dueDate.plusDays(1)));

        var result = taskService.getTasksForGroupWithUser(GROUP_ID, filter, CREATOR);

        assertEquals(1, result.size());
        assertEquals(TASK_ID, result.getFirst().taskId());
    }

    @Test
    void previewsOnlyActiveBonusRulesApplicableToTheTask() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findAllByGroupAndDeletedAtIsNull(group)).thenReturn(List.of(task));
        var activeRule = new DateRule(group, "Full year", BonusAction.SUM, 2.0, MonthDay.of(1, 1), MonthDay.of(12, 31));
        var inactiveRule =
                new DateRule(group, "Inactive", BonusAction.SUM, 100.0, MonthDay.of(1, 1), MonthDay.of(12, 31));
        inactiveRule.setActive(false);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(activeRule));
        TaskFilterDTO filter = new TaskFilterDTO(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());

        var result =
                taskService.getTasksForGroupWithUser(GROUP_ID, filter, CREATOR).getFirst();

        assertEquals(INITIAL_VALUATION, result.bonusPreview().baseValue());
        assertEquals(INITIAL_VALUATION + 2.0, result.bonusPreview().finalValue());
        assertTrue(result.bonusPreview().hasActiveBonusRules());
        assertEquals(List.of("Full year"), result.bonusPreview().appliedRuleNames());
    }

    @Test
    void deletesTaskUsingSoftDelete() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        taskManagementService.deleteTask(task);

        assertNotNull(task.getDeletedAt());
        verify(taskRepository).save(task);
    }

    @Test
    void nonAdminCannotDeleteTask() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        var notCreator =
                new User("not_creator", "Not Creator", "not_creator@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(notCreator, "id", 2L);
        var notCreatorNorAdmin = new GroupMember(group, notCreator, GroupRole.MEMBER);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(groupService.requireMember(GROUP_ID, notCreator.getId())).thenReturn(notCreatorNorAdmin);

        assertThrows(
                MissingPermissionsException.class, () -> taskService.deleteTaskWithUser(TASK_ID, notCreator.getId()));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void submissionIsAssociatedWithTaskAndGroupMember() throws Exception {
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> {
            TaskSubmission submission = invocation.getArgument(0);
            ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
            return submission;
        });
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());
        when(fileService.storeFile(eq(file), eq("submissions/20/evidence"), any()))
                .thenReturn("/submissions/20/evidence/evidence.png");

        var result =
                taskService.submitTaskWithUser(TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR);

        assertEquals(TASK_ID, result.taskId());
        assertEquals("user_1", result.submittedByUsername());
        verify(submissionRepository, times(2)).save(any(TaskSubmission.class));
        verify(eventPublisher).publishEvent(any(SubmissionReviewRequestedEvent.class));
    }

    @Test
    void adminOnlyReviewerCannotSubmitTaskWithApprovalNeeded() throws Exception {
        creator.changeRole(GroupRole.MEMBER);
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(
                ConflictException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), REVIEWER));

        verify(submissionRepository, never()).save(any(TaskSubmission.class));
        verify(fileService, never()).storeFile(any(), any(), any());
    }

    @Test
    void distributesActivityPointsEquallyWhenSubmissionIsApprovedAutomatically() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        taskService.submitTaskWithUser(TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR);

        assertEquals(
                List.of(5.0, 5.0),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        assertTrue(task.isPointsDistributed());
        verify(taskRepository).save(task);
        verify(eventPublisher, never()).publishEvent(any(SubmissionReviewRequestedEvent.class));
    }

    @Test
    void appliesActiveBonusRulesWhenDistributingPoints() throws Exception {
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        var rule = new DateRule(group, "Full year", BonusAction.SUM, 2.0, MonthDay.of(1, 1), MonthDay.of(12, 31));
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        var submission = new TaskSubmission(task, creator, null, "Done");
        ReflectionTestUtils.setField(submission, "createdAt", VOTING_OPEN);

        taskPointsService.distributePointsIfApproved(submission);

        assertEquals(
                List.of(12.0),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
    }

    @Test
    void ignoresInactiveBonusRulesWhenDistributingPoints() throws Exception {
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        var rule = new DateRule(group, "Inactive", BonusAction.SUM, 100.0, MonthDay.of(1, 1), MonthDay.of(12, 31));
        rule.setActive(false);
        // El repositorio ya filtra por active, pero el servicio también ignora reglas inactivas.
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        var submission = new TaskSubmission(task, creator, null, "Done");
        ReflectionTestUtils.setField(submission, "createdAt", VOTING_OPEN);

        taskPointsService.distributePointsIfApproved(submission);

        assertEquals(
                List.of((double) INITIAL_VALUATION),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
    }

    /* ====== POINTS VALIDITY ====== */

    @Test
    void pointsCreditedOnApprovalExpireAfterTheGroupPointsValidity() throws Exception {
        group.changePointsValidity(10);
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);

        taskPointsService.distributePointsIfApproved(new TaskSubmission(task, creator, null, "Done"));

        PointMovement movement = creator.getPointMovements().getLast();
        assertEquals(movement.getObtainedAt().plusDays(10), movement.getExpiresAt());
    }

    @Test
    void pointsCreditedOnApprovalUseTheDefaultValidityWhenTheGroupHasNone() throws Exception {
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);

        taskPointsService.distributePointsIfApproved(new TaskSubmission(task, creator, null, "Done"));

        PointMovement movement = creator.getPointMovements().getLast();
        assertEquals(movement.getObtainedAt().plus(DEFAULT_POINTS_VALIDITY), movement.getExpiresAt());
    }

    @Test
    void changingTheGroupPointsValidityKeepsTheExpirationOfCreditedPoints() throws Exception {
        group.changePointsValidity(10);
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        taskPointsService.distributePointsIfApproved(new TaskSubmission(task, creator, null, "Done"));
        PointMovement movement = creator.getPointMovements().getLast();
        var expiresAt = movement.getExpiresAt();

        group.changePointsValidity(3);

        assertEquals(expiresAt, movement.getExpiresAt());
        assertEquals(movement.getObtainedAt().plusDays(10), movement.getExpiresAt());
    }

    /* ====== SPECIAL-DATE BONUSES USE THE SUBMISSION DATE, NOT THE APPROVAL DATE ====== */

    @Test
    void dateRangeBonusUsesSubmissionDateWhenApprovedAfterTheRange() throws Exception {
        var rule = new DateRule(group, "May", BonusAction.SUM, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-05-17T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre fuera del rango de la regla.
        atInstant(
                Instant.parse("2026-06-10T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of(12.0), pointsAwardedToParticipants());
    }

    @Test
    void dateRangeBonusDoesNotUseApprovalDateWhenSubmissionWasOutsideTheRange() throws Exception {
        var rule = new DateRule(group, "May", BonusAction.SUM, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-04-10T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre dentro del rango, pero la entrega fue fuera del rango.
        atInstant(
                Instant.parse("2026-05-17T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of((double) INITIAL_VALUATION), pointsAwardedToParticipants());
    }

    @Test
    void birthdayBonusUsesSubmissionDateWhenApprovedOnAnotherDay() throws Exception {
        ReflectionTestUtils.setField(creator.getUser(), "birthDate", LocalDate.of(2000, 5, 17));
        var rule = new BirthdayRule(group, "Birthday", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-05-17T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre un día que no es el cumpleaños del miembro.
        atInstant(
                Instant.parse("2026-06-10T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of(12.0), pointsAwardedToParticipants());
    }

    @Test
    void birthdayBonusDoesNotUseApprovalDateWhenSubmissionWasOnAnotherDay() throws Exception {
        ReflectionTestUtils.setField(creator.getUser(), "birthDate", LocalDate.of(2000, 5, 17));
        var rule = new BirthdayRule(group, "Birthday", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-06-01T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre el día del cumpleaños, pero la entrega fue otro día.
        atInstant(
                Instant.parse("2026-05-17T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of((double) INITIAL_VALUATION), pointsAwardedToParticipants());
    }

    @Test
    void weekendBonusUsesSubmissionDateWhenApprovedOnAWeekday() throws Exception {
        var rule = new WeekendRule(group, "Weekend", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-05-16T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre un miércoles.
        atInstant(
                Instant.parse("2026-05-20T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of(12.0), pointsAwardedToParticipants());
    }

    @Test
    void weekendBonusDoesNotUseApprovalDateWhenSubmissionWasOnAWeekday() throws Exception {
        var rule = new WeekendRule(group, "Weekend", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission submission = submissionCreatedAt("2026-05-20T15:00:00Z");
        mockApprovalOf(submission, SUBMISSION_ID);

        // La aprobación ocurre un sábado, pero la entrega fue un miércoles.
        atInstant(
                Instant.parse("2026-05-23T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of((double) INITIAL_VALUATION), pointsAwardedToParticipants());
    }

    @Test
    void birthdayBonusOfAnAppealKeepsTheOriginalSubmissionDate() throws Exception {
        ReflectionTestUtils.setField(creator.getUser(), "birthDate", LocalDate.of(2000, 5, 17));
        var rule = new BirthdayRule(group, "Birthday", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission original = rejectedSubmissionCreatedAt("2026-05-17T15:00:00Z");
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(false);
        mockAppealSave("2026-06-01T15:00:00Z");

        taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("It is clean", null), CREATOR);
        TaskSubmission appeal = original.getAppealedBy();
        mockApprovalOf(appeal, 21L);

        // Se aprueba la apelación mucho después del cumpleaños.
        atInstant(
                Instant.parse("2026-06-10T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        21L, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of(12.0), pointsAwardedToParticipants());
    }

    @Test
    void weekendBonusOfAnAppealDoesNotUseTheAppealDate() throws Exception {
        var rule = new WeekendRule(group, "Weekend", BonusAction.SUM, 2.0);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskSubmission original = rejectedSubmissionCreatedAt("2026-05-20T15:00:00Z");
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(false);
        // La apelación se crea un sábado, pero la entrega original fue un miércoles.
        mockAppealSave("2026-05-23T15:00:00Z");

        taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("It is clean", null), CREATOR);
        TaskSubmission appeal = original.getAppealedBy();
        mockApprovalOf(appeal, 21L);

        atInstant(
                Instant.parse("2026-05-27T15:00:00Z"),
                () -> taskService.reviewSubmission(
                        21L, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));

        assertEquals(List.of((double) INITIAL_VALUATION), pointsAwardedToParticipants());
    }

    /* ====== COMBO RULES ====== */

    @Test
    void comboBonusIsCreditedWhenAllRequiredTasksAreApprovedInTheWeek() throws Exception {
        var rule = new ComboRule(group, "Weekly combo", category, BonusAction.SUM, 5.0, 2);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        TaskSubmission first = submissionCreatedAt("2026-05-12T15:00:00Z");
        TaskSubmission second = submissionCreatedAt("2026-05-16T15:00:00Z");
        ReflectionTestUtils.setField(creator, "submissions", List.of(first, second));

        taskPointsService.distributePointsIfApproved(second);

        assertEquals(List.of(15.0), pointsAwardedToParticipants());
    }

    @Test
    void comboBonusIsNotCreditedBeforeAllRequiredTasksAreApproved() throws Exception {
        var rule = new ComboRule(group, "Weekly combo", category, BonusAction.SUM, 5.0, 3);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        TaskSubmission first = submissionCreatedAt("2026-05-12T15:00:00Z");
        TaskSubmission second = submissionCreatedAt("2026-05-14T15:00:00Z");
        Task pendingTask = createTask("Pending combo task", LocalDate.now().plusDays(1));
        TaskSubmission pending = new TaskSubmission(pendingTask, creator, null, "Done");
        ReflectionTestUtils.setField(pending, "createdAt", Instant.parse("2026-05-16T15:00:00Z"));
        ReflectionTestUtils.setField(creator, "submissions", List.of(first, second, pending));

        taskPointsService.distributePointsIfApproved(second);

        assertEquals(List.of((double) INITIAL_VALUATION), pointsAwardedToParticipants());
    }

    @Test
    void comboBonusUsesTheSubmissionWeekWhenApprovalIsDelayed() throws Exception {
        var rule = new ComboRule(group, "Weekly combo", category, BonusAction.SUM, 5.0, 2);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        TaskSubmission first = submissionCreatedAt("2026-05-12T15:00:00Z");
        TaskSubmission second = submissionCreatedAt("2026-05-16T15:00:00Z");
        ReflectionTestUtils.setField(creator, "submissions", List.of(first, second));

        // La aprobación ocurre semanas después, pero el combo corresponde a la semana de las entregas.
        atInstant(Instant.parse("2026-06-10T15:00:00Z"), () -> taskPointsService.distributePointsIfApproved(second));

        assertEquals(List.of(15.0), pointsAwardedToParticipants());
    }

    @Test
    void appliesAllMatchingBonusRulesAccumulatingTheirEffects() throws Exception {
        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        var sumRule = new DateRule(group, "May +2", BonusAction.SUM, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
        var productRule =
                new DateRule(group, "May x2", BonusAction.PRODUCT, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(sumRule, productRule));
        TaskSubmission submission = submissionCreatedAt("2026-05-17T15:00:00Z");

        taskPointsService.distributePointsIfApproved(submission);

        assertEquals(List.of(24.0), pointsAwardedToParticipants());
    }

    @Test
    void previewUsesTheCurrentMomentForDateRules() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findAllByGroupAndDeletedAtIsNull(group)).thenReturn(List.of(task));
        var rule = new DateRule(group, "May", BonusAction.SUM, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));
        TaskFilterDTO filter = new TaskFilterDTO(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
        var previews = new TaskBonusPreviewDTO[2];

        atInstant(
                Instant.parse("2026-05-17T15:00:00Z"),
                () -> previews[0] = taskService
                        .getTasksForGroupWithUser(GROUP_ID, filter, CREATOR)
                        .getFirst()
                        .bonusPreview());
        atInstant(
                Instant.parse("2026-06-17T15:00:00Z"),
                () -> previews[1] = taskService
                        .getTasksForGroupWithUser(GROUP_ID, filter, CREATOR)
                        .getFirst()
                        .bonusPreview());

        assertEquals(INITIAL_VALUATION + 2.0, previews[0].finalValue());
        assertEquals(List.of("May"), previews[0].appliedRuleNames());
        assertEquals((double) INITIAL_VALUATION, previews[1].finalValue());
        assertTrue(previews[1].appliedRuleNames().isEmpty());
    }

    @Test
    void distributesRemainderInAssignmentOrder() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 3);
        var anotherUser =
                new User("another_member", "Another Member", "another@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(anotherUser, "id", 4L);
        var anotherMember = group.addMember(anotherUser, GroupRole.MEMBER);
        assertTrue(task.addParticipant(reviewer));
        assertTrue(task.addParticipant(anotherMember));

        task.setApprovalMethod(ApprovalMethod.NO_APPROVAL_NEEDED);
        TaskSubmission submission = new TaskSubmission(task, creator, null, "Done");

        taskPointsService.distributePointsIfApproved(submission);

        assertEquals(
                List.of(10.0 / 3.0, 10.0 / 3.0, 10.0 / 3.0),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        assertTrue(task.isPointsDistributed());

        taskPointsService.distributePointsIfApproved(submission);
        verify(taskRepository).save(task);
    }

    @Test
    void rejectsSubmissionWhenActivityParticipantLimitHasBeenExceeded() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        ReflectionTestUtils.setField(task, "maxParticipants", 1);
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var error = assertThrows(
                ConflictException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR));

        assertTrue(error.getMessage().contains("participant limit"));
        assertTrue(error.getMessage().contains("Evidence was not saved"));
        verify(submissionRepository, never()).save(any(TaskSubmission.class));
    }

    @Test
    void submissionStoresUploadedEvidenceFile() throws Exception {
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> {
            TaskSubmission submission = invocation.getArgument(0);
            ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
            return submission;
        });
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());
        when(fileService.storeFile(eq(file), eq("submissions/20/evidence"), any()))
                .thenReturn("/submissions/20/evidence/stored-evidence.png");

        var result =
                taskService.submitTaskWithUser(TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR);

        assertEquals(
                "/submissions/20/evidence/stored-evidence.png",
                result.evidences().getFirst().evidenceUrl());
        verify(fileService).storeFile(eq(file), eq("submissions/20/evidence"), any());
    }

    @Test
    void submissionRejectsEvidenceFileWithInvalidExtension() throws Exception {
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        var file = new MockMultipartFile("file", "notes.txt", "text/plain", "content".getBytes());

        assertThrows(
                InvalidEvidenceException.class,
                () -> taskService.submitTaskWithUser(
                        TASK_ID, new TaskSubmissionCreateDTO("Done", List.of(file)), CREATOR));

        verify(fileService, never()).storeFile(any(), any(), any());
        verify(submissionRepository, never()).save(any(TaskSubmission.class));
    }

    @Test
    void listsSubmissionsUsingTaskGroupForAuthorization() throws Exception {
        var notCreator =
                new User("not_creator", "Not Creator", "not_creator@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(notCreator, "id", 2L);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR))
                .thenReturn(new GroupMember(group, notCreator, GroupRole.MEMBER));
        when(submissionRepository.findByTaskId(TASK_ID)).thenReturn(List.of());

        var result = taskService.getSubmissionsByTask(TASK_ID, CREATOR);

        assertEquals(List.of(), result);
        verify(groupService).requireMember(GROUP_ID, CREATOR);
    }

    @Test
    void reviewRejectsSubmissionByItsOwnCreator() throws Exception {
        when(groupService.requireReviewer(GROUP_ID, CREATOR)).thenReturn(creator);
        TaskSubmission submission = new TaskSubmission(task, creator, "https://example.com/evidence", "Done");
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
        var anotherUser =
                new User("another_member", "Another Member", "another@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(anotherUser, "id", 4L);
        var anotherMember = group.addMember(anotherUser, GroupRole.MEMBER);
        assertTrue(task.addParticipant(anotherMember));
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        TaskSubmission submission = new TaskSubmission(task, creator, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewer_UserId(SUBMISSION_ID, REVIEWER))
                .thenReturn(false);
        when(reviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(groupMemberRepository.findByGroupIdAndRoleInAndActiveTrue(eq(GROUP_ID), any()))
                .thenReturn(List.of(reviewer));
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
                List.of(5.0, 5.0),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipant::getPointsAwarded)
                        .toList());
        verify(reviewRepository).save(any());
        verify(taskRepository).save(task);
        verify(eventPublisher).publishEvent(any(SubmissionApprovedEvent.class));
    }

    @Test
    void reviewerWhoParticipatesCannotReviewTheSubmission() throws Exception {
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        assertTrue(task.addParticipant(reviewer));
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        TaskSubmission submission = new TaskSubmission(task, creator, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectingSubmissionPublishesRejectedEvent() throws Exception {
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        TaskSubmission submission = new TaskSubmission(task, creator, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewer_UserId(SUBMISSION_ID, REVIEWER))
                .thenReturn(false);
        when(reviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(submission)).thenReturn(submission);

        taskService.reviewSubmission(
                SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.REJECTED, "Not clean"), REVIEWER);

        verify(eventPublisher).publishEvent(any(SubmissionRejectedEvent.class));
        verify(eventPublisher, never()).publishEvent(any(SubmissionApprovedEvent.class));
    }

    @Test
    void partialApprovalDoesNotPublishAnyEvent() throws Exception {
        var secondReviewerUser = new User("user_4", "Second", "second@example.com", "password", UserRole.USER, null);
        group.addMember(secondReviewerUser, GroupRole.REVIEWER);
        ReflectionTestUtils.setField(task, "approvalMethod", ApprovalMethod.ALL_REVIEWERS_APPROVED);
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        TaskSubmission submission = new TaskSubmission(task, creator, "https://example.com/evidence", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewer_UserId(SUBMISSION_ID, REVIEWER))
                .thenReturn(false);
        when(reviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(submission)).thenReturn(submission);

        taskService.reviewSubmission(
                SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    /* ====== RE-REVIEW OF REJECTED SUBMISSIONS TESTS - SCRUM-23 ====== */

    // Arma una entrega de 'submitter' que ya fue rechazada
    private TaskSubmission rejectedSubmissionBy(GroupMember submitter) {
        TaskSubmission submission =
                new TaskSubmission(task, submitter, "/submissions/20/evidence/original.png", "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        submission.addReview(new TaskReview(submission, reviewer, TaskReviewResult.REJECTED, "Not clean"));
        return submission;
    }

    // Simula que la base le asigna 'id' a lo que se guarda
    private void mockSaveAssigningId(Long id) {
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> {
            TaskSubmission saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", id);
            return saved;
        });
    }

    @Test
    void appealWithOnlyCommentKeepsOriginalEvidence() throws Exception {
        TaskSubmission original = rejectedSubmissionBy(creator);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(false);
        mockSaveAssigningId(21L);

        var result = taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("It is clean", null), CREATOR);

        assertEquals(21L, result.id());
        assertEquals(
                "/submissions/20/evidence/original.png",
                result.evidences().getFirst().evidenceUrl());
        assertEquals("It is clean", result.comment());
        verify(submissionRepository).save(argThat(saved -> saved.getAppealOf() == original));
        verify(fileService, never()).storeFile(any(), any(), any());
        verify(eventPublisher).publishEvent(any(SubmissionReviewRequestedEvent.class));
    }

    @Test
    void appealWithNewFileStoresItInTheAppealFolder() throws Exception {
        TaskSubmission original = rejectedSubmissionBy(creator);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(false);
        mockSaveAssigningId(21L);
        var file = new MockMultipartFile("file", "new.png", "image/png", "content".getBytes());
        when(fileService.storeFile(eq(file), eq("submissions/21/evidence"), any()))
                .thenReturn("/submissions/21/evidence/new.png");

        var result = taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO(null, List.of(file)), CREATOR);

        assertEquals(
                "/submissions/21/evidence/new.png", result.evidences().getLast().evidenceUrl());
        assertEquals("Done", result.comment());
    }

    @Test
    void appealRejectsFileWhenTaskDoesNotAcceptEvidence() throws Exception {
        Task taskWithoutEvidence = new Task(
                group,
                category,
                creator,
                "Tidy up",
                1,
                1,
                ArgentinaTime.dateAtEndOfDay(LocalDate.now().plusDays(1)),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                null,
                INITIAL_VALUATION);
        TaskSubmission original = new TaskSubmission(taskWithoutEvidence, creator, null, "Done");
        ReflectionTestUtils.setField(original, "id", SUBMISSION_ID);
        original.addReview(new TaskReview(original, reviewer, TaskReviewResult.REJECTED, "Not done"));
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(false);
        var file = new MockMultipartFile("file", "new.png", "image/png", "content".getBytes());

        assertThrows(
                InvalidEvidenceException.class,
                () -> taskService.submitAppeal(
                        SUBMISSION_ID, new TaskSubmissionAppealDTO(null, List.of(file)), CREATOR));
        verify(submissionRepository, never()).save(any(TaskSubmission.class));
    }

    @Test
    void appealRejectsSubmissionOfAnotherMember() throws Exception {
        TaskSubmission original = rejectedSubmissionBy(creator);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("Please", null), REVIEWER));
    }

    @Test
    void appealRejectsPendingSubmission() throws Exception {
        TaskSubmission pending = new TaskSubmission(task, creator, "/submissions/20/evidence/x.png", "Done");
        ReflectionTestUtils.setField(pending, "id", SUBMISSION_ID);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(pending));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);

        assertThrows(
                ConflictException.class,
                () -> taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("Please", null), CREATOR));
    }

    @Test
    void rejectedAppealCannotBeAppealedAgain() throws Exception {
        TaskSubmission original = rejectedSubmissionBy(creator);
        TaskSubmission appeal =
                new TaskSubmission(original, original.getEvidences().getFirst().getEvidenceUrl(), "It is clean");
        ReflectionTestUtils.setField(appeal, "id", 21L);
        appeal.addReview(new TaskReview(appeal, reviewer, TaskReviewResult.REJECTED, "Still not clean"));
        when(submissionRepository.findById(21L)).thenReturn(Optional.of(appeal));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);

        var exception = assertThrows(
                ConflictException.class,
                () -> taskService.submitAppeal(21L, new TaskSubmissionAppealDTO("Please", null), CREATOR));
        assertEquals("The rejection of an appeal is final.", exception.getMessage());
    }

    @Test
    void submissionCannotBeAppealedTwice() throws Exception {
        TaskSubmission original = rejectedSubmissionBy(creator);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(original));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(submissionRepository.existsByAppealOfId(SUBMISSION_ID)).thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> taskService.submitAppeal(SUBMISSION_ID, new TaskSubmissionAppealDTO("Again", null), CREATOR));
    }

    @Test
    void reviewRejectsAlreadyResolvedSubmission() throws Exception {
        TaskSubmission rejected = rejectedSubmissionBy(creator);
        when(submissionRepository.findById(SUBMISSION_ID)).thenReturn(Optional.of(rejected));
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);

        assertThrows(
                ConflictException.class,
                () -> taskService.reviewSubmission(
                        SUBMISSION_ID, new TaskReviewCreateDTO(TaskReviewResult.APPROVED, "Looks good"), REVIEWER));
    }

    @Test
    void allReviewersApprovalIsNotMetWhenNobodyCanReview() {
        // El único reviewer es el autor, así que no queda nadie elegible
        TaskSubmission submission = new TaskSubmission(task, reviewer, "/submissions/20/evidence/x.png", "Done");

        assertFalse(ApprovalMethod.ALL_REVIEWERS_APPROVED.meetsConditionsForApproval(submission));
    }

    @Test
    void createsValuationForGroupMember() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskValuationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        atInstant(VOTING_OPEN, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR));

        verify(taskValuationRepository).save(any());
        assertEquals(1, task.getValuations().size());
        assertEquals(25L, task.getValuations().getFirst().getScore());
        assertEquals(INITIAL_VALUATION, task.getValuation());
    }

    @Test
    void createsValuationForMemberThatDidNotValueYet() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(taskValuationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        atInstant(VOTING_OPEN, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 30, REVIEWER));

        assertEquals(2, task.getValuations().size());
        assertEquals(INITIAL_VALUATION, task.getValuation());
        verify(taskValuationRepository).save(any());
    }

    @Test
    void updatesValuationOfMemberThatAlreadyValued() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskValuationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        atInstant(VOTING_OPEN, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR));
        atInstant(VOTING_OPEN, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 40, CREATOR));

        assertEquals(1, task.getValuations().size());
        assertEquals(INITIAL_VALUATION, task.getValuation());
        verify(taskValuationRepository, times(2)).save(any());
    }

    @Test
    void rejectsValuationWhenTaskIsNotActive() throws Exception {
        var expiredTask = createTask("Expired task", ArgentinaTime.toLocalDate(VOTING_OPEN.minus(1, ChronoUnit.DAYS)));
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(expiredTask));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);

        atInstant(
                VOTING_OPEN,
                () -> assertThrows(
                        ConflictException.class, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR)));

        verify(taskValuationRepository, never()).save(any());
    }

    @Test
    void rejectsValuationDuringTheLastFiveMinutesOfTheHour() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);

        atInstant(
                VOTING_CLOSED,
                () -> assertThrows(
                        ConflictException.class, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR)));

        verify(taskValuationRepository, never()).save(any());
    }

    @Test
    void rejectsValuationWhenTaskDoesNotExist() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchEntityException.class, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR));
        verify(taskValuationRepository, never()).save(any());
    }

    @Test
    void rejectsValuationWhenUserIsNotAMemberOfTheGroup() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                MissingPermissionsException.class, () -> taskService.createOrUpdateTaskValuation(TASK_ID, 25, CREATOR));
        verify(taskValuationRepository, never()).save(any());
    }

    @Test
    void listsHistoricalValuationsOfTask() throws Exception {
        var firstClosing = Instant.parse("2026-01-01T10:00:00Z");
        var secondClosing = Instant.parse("2026-01-01T11:00:00Z");
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(historicalTaskValuationRepository.findByTask(task))
                .thenReturn(List.of(
                        new HistoricalTaskValuation(task, firstClosing, 12L),
                        new HistoricalTaskValuation(task, secondClosing, 18L)));

        var result = taskService.getHistoricalTaskValuationsWithUser(TASK_ID, CREATOR);

        assertEquals(2, result.size());
        assertEquals(firstClosing, result.getFirst().timestamp());
        assertEquals(12L, result.getFirst().value());
        assertEquals(secondClosing, result.getLast().timestamp());
        assertEquals(18L, result.getLast().value());
    }

    @Test
    void rejectsHistoricalValuationsWhenTaskDoesNotExist() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThrows(
                NoSuchEntityException.class, () -> taskService.getHistoricalTaskValuationsWithUser(TASK_ID, CREATOR));
    }

    @Test
    void rejectsHistoricalValuationsWhenUserIsNotAMemberOfTheGroup() throws Exception {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(groupService.requireMember(GROUP_ID, CREATOR))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                MissingPermissionsException.class,
                () -> taskService.getHistoricalTaskValuationsWithUser(TASK_ID, CREATOR));
    }

    @Test
    void savesHistoricalValuationOfActiveTasksWhenVotingCloses() throws Exception {
        var expiredTask = createTask("Expired task", ArgentinaTime.today().minusDays(1));
        when(taskRepository.findAll()).thenReturn(List.of(task, expiredTask));
        when(historicalTaskValuationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        taskValuationService.saveTaskValuationsAtClose();

        var captor = ArgumentCaptor.forClass(HistoricalTaskValuation.class);
        verify(historicalTaskValuationRepository, times(1)).save(captor.capture());
        assertEquals(task, captor.getValue().getTask());
        assertEquals(INITIAL_VALUATION, captor.getValue().getValue());
        assertNotNull(captor.getValue().getClosingTime());
    }

    @Test
    void mapsAverageValuationOfTaskToItsDTO() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, CREATOR)).thenReturn(creator);
        when(taskRepository.findAllByGroupAndDeletedAtIsNull(group)).thenReturn(List.of(task));
        var filter = new TaskFilterDTO(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());

        var result = taskService.getTasksForGroupWithUser(GROUP_ID, filter, CREATOR);

        assertEquals(1, result.size());
        assertEquals((double) INITIAL_VALUATION, result.getFirst().averageValuation());
    }

    private TaskSubmission submissionCreatedAt(String instant) {
        TaskSubmission submission = new TaskSubmission(task, creator, null, "Done");
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        ReflectionTestUtils.setField(submission, "createdAt", Instant.parse(instant));
        return submission;
    }

    private TaskSubmission rejectedSubmissionCreatedAt(String instant) {
        TaskSubmission submission = submissionCreatedAt(instant);
        submission.addReview(new TaskReview(submission, reviewer, TaskReviewResult.REJECTED, "Not clean"));
        return submission;
    }

    /** Simula el guardado de una apelación, asignándole id y createdAt como haría la base. */
    private void mockAppealSave(String createdAt) {
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(invocation -> {
            TaskSubmission saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                ReflectionTestUtils.setField(saved, "id", 21L);
                if (saved.getCreatedAt() == null) {
                    ReflectionTestUtils.setField(saved, "createdAt", Instant.parse(createdAt));
                }
            }
            return saved;
        });
    }

    private void mockApprovalOf(TaskSubmission submission, Long submissionId) throws Exception {
        when(groupService.requireReviewer(GROUP_ID, REVIEWER)).thenReturn(reviewer);
        when(submissionRepository.findById(submissionId)).thenReturn(Optional.of(submission));
        when(reviewRepository.existsBySubmissionIdAndReviewer_UserId(submissionId, REVIEWER))
                .thenReturn(false);
        when(reviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(submissionRepository.save(submission)).thenReturn(submission);
        when(taskRepository.save(task)).thenReturn(task);
    }

    private List<Double> pointsAwardedToParticipants() {
        return task.getParticipantAssignments().stream()
                .map(TaskParticipant::getPointsAwarded)
                .toList();
    }

    private Task createTask(String title, LocalDate dueDate) {
        Task task = new Task(
                group,
                category,
                creator,
                title,
                1,
                1,
                ArgentinaTime.dateAtEndOfDay(LocalDate.now().plusDays(1)),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                INITIAL_VALUATION);
        ReflectionTestUtils.setField(task, "dueDate", ArgentinaTime.dateAtEndOfDay(dueDate));
        return task;
    }

    /** Runs the given action with the clock frozen at the given instant. */
    private void atInstant(Instant instant, ThrowingRunnable action) throws Exception {
        try (MockedStatic<Instant> mockedInstant = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
            mockedInstant.when(Instant::now).thenReturn(instant);
            action.run();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
