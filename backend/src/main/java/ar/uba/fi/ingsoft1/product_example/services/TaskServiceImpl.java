package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.*;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.*;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.HistoricalTaskValuation;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.services.repositories.*;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private static final String HOUSEHOLD_TASKS_CATEGORY = "Tareas del hogar";
    private static final List<String> PREDEFINED_TASKS = List.of(
            "Cocinar",
            "Lavar la ropa",
            "Lavar los platos",
            "Ordenar",
            "Hacer las compras",
            "Limpiar el baño",
            "Pasar la aspiradora",
            "Sacar la basura");

    private final TaskRepository taskRepository;
    private final GroupRepository groupRepository;
    private final GroupServiceImpl groupService;
    private final TaskSubmissionRepository submissionRepository;
    private final TaskReviewRepository reviewRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final TaskValuationRepository taskValuationRepository;
    private final HistoricalTaskValuationRepository historicalTaskValuationRepository;
    private final TaskParticipantRepository taskParticipantRepository;

    @Override
    public void seedTasksForGroup(Long groupId, Long creatorId) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        GroupMember creator = group.getMembers().stream()
                .filter(member -> member.getUser().getId().equals(creatorId))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(creatorId));
        GroupCategory category = group.getCategories().stream()
                .filter(existing -> existing.getName().equals(HOUSEHOLD_TASKS_CATEGORY))
                .findFirst()
                .orElseGet(() -> group.addCategory(HOUSEHOLD_TASKS_CATEGORY));

        Date dueDate = Date.from(Instant.now().plus(1, ChronoUnit.DAYS));

        final var initialValue = 5L;
        taskRepository.saveAll(PREDEFINED_TASKS.stream()
                .map(title -> new Task(
                        group,
                        category,
                        creator,
                        title,
                        1,
                        1,
                        dueDate,
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.MEDIUM,
                        EvidenceType.NONE,
                        initialValue))
                .toList());
    }

    @Override
    public List<TaskDTO> getTasksForGroupWithUser(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return getTasksForGroupWithUser(
                groupId, new TaskFilterDTO(null, null, null, null, null, null, null, null), userId);
    }

    @Override
    public List<TaskDTO> getTasksForGroupWithUser(Long groupId, TaskFilterDTO filter, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireMember(groupId, userId);
        Optional<GroupMember> creator = filter.creatorUsername()
                .flatMap(username -> groupMemberRepository.findByGroupIdAndUsername(groupId, username));
        return getTasksForGroup(groupId).stream()
                .filter(task -> filter.title()
                        .map(title -> task.getTitle().toLowerCase().contains(title.toLowerCase()))
                        .orElse(true))
                .filter(task -> filter.categoryName()
                        .map(category -> task.getGroupCategory().getName().equalsIgnoreCase(category))
                        .orElse(true))
                .filter(task -> creator.map(m -> task.getCreator().equals(m)).orElse(true))
                .filter(task -> filter.priority()
                        .map(priority -> task.getPriority() == priority)
                        .orElse(true))
                .filter(task -> filter.approvalMethod()
                        .map(method -> task.getApprovalMethod() == method)
                        .orElse(true))
                .filter(task -> filter.evidenceType()
                        .map(type -> task.getEvidenceType() == type)
                        .orElse(true))
                .filter(task -> filter.dueDateFrom()
                        .map(date -> !task.getDueDate().before(Date.from(date)))
                        .orElse(true))
                .filter(task -> filter.dueDateTo()
                        .map(date -> !task.getDueDate().after(Date.from(date)))
                        .orElse(true))
                .map(TaskMapper::mapToDTO)
                .toList();
    }

    List<Task> getTasksForGroup(Long groupId) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        return taskRepository.findAllByGroupAndDeletedAtIsNull(group);
    }

    @Override
    public TaskDTO createTaskWithUser(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        groupService.requireMember(groupId, creatorId);
        return TaskMapper.mapToDTO(createTask(groupId, creatorId, createTaskDTO));
    }

    Task createTask(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, ConflictException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        var dto = createTaskDTO;
        var category = group.getCategories().stream()
                .filter(c -> c.getGroup().equals(group) && c.getName().equals(dto.categoryName()))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(dto.categoryName()));

        var taskCreator = group.getMembers().stream()
                .filter(m -> m.getUser().getId().equals(creatorId))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(creatorId));

        taskCreator = groupMemberRepository
                .findByIdForUpdate(taskCreator.getId())
                .orElseThrow(() -> new NoSuchEntityException(creatorId));
        ensureCategoryCooldownElapsed(category, taskCreator);
        var task = new Task(
                group,
                category,
                taskCreator,
                dto.title(),
                dto.maxMembersPerSubmission(),
                dto.maxParticipants(),
                dto.dueDate(),
                dto.approvalMethod(),
                dto.priority(),
                dto.evidenceType(),
                dto.initialValue());

        task.setValuation(taskCreator, createTaskDTO.initialValue());
        return taskRepository.save(task);
    }

    @Override
    public TaskDTO assignParticipantWithUser(Long taskId, String username, Long assignerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        Task task = taskRepository.findByIdForUpdate(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember assigner = groupService.requireMember(groupId, assignerId);

        if (task.getStatus() != TaskStatus.ACTIVE) {
            throw new ConflictException("Participants can only be assigned to active activities.");
        }

        GroupMember participant = assigner;
        if (username != null && !username.equals(assigner.getUsername())) {
            if (!task.getCreator().getUsername().equals(assigner.getUsername())) {
                throw new MissingPermissionsException("Only the activity creator can assign another participant.");
            }
            participant = task.getGroup().getMembers().stream()
                    .filter(member -> member.getUsername().equals(username))
                    .findFirst()
                    .orElseThrow(() -> new NoSuchEntityException(username));
        }

        GroupMember targetParticipant = participant;
        String targetUsername = targetParticipant.getUsername();
        boolean alreadyAssigned = task.getParticipants().stream()
                .anyMatch(member -> member.getUsername().equals(targetUsername));
        if (alreadyAssigned) {
            return TaskMapper.mapToDTO(task);
        }

        targetParticipant = groupMemberRepository
                .findByIdForUpdate(targetParticipant.getId())
                .orElseThrow(() -> new NoSuchEntityException(targetUsername));
        ensureCategoryCooldownElapsed(task.getGroupCategory(), targetParticipant);
        if (!task.addParticipant(targetParticipant)) {
            throw new ConflictException("This activity has reached its maximum participant capacity.");
        }
        return TaskMapper.mapToDTO(taskRepository.save(task));
    }

    private void ensureCategoryCooldownElapsed(GroupCategory category, GroupMember participant)
            throws ConflictException {
        Duration cooldown = category.getCooldown();
        if (cooldown == null || cooldown.isZero() || cooldown.isNegative()) {
            return;
        }

        var lastAssignment = taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                participant, category);
        if (lastAssignment.isEmpty()) {
            return;
        }

        Instant availableAt = lastAssignment.get().getAssignedAt().plus(cooldown);
        Duration remaining = Duration.between(Instant.now(), availableAt);
        if (!remaining.isNegative() && !remaining.isZero()) {
            throw new ConflictException(
                    "You can join another activity in this category in " + formatRemainingTime(remaining) + ".");
        }
    }

    private String formatRemainingTime(Duration remaining) {
        long seconds = remaining.getSeconds() + (remaining.getNano() > 0 ? 1 : 0);
        long days = seconds / 86_400;
        long hours = (seconds % 86_400) / 3_600;
        long minutes = (seconds % 3_600) / 60;
        long remainingSeconds = seconds % 60;
        List<String> parts = new java.util.ArrayList<>();
        if (days > 0) parts.add(days + (days == 1 ? " day" : " days"));
        if (hours > 0) parts.add(hours + (hours == 1 ? " hour" : " hours"));
        if (minutes > 0) parts.add(minutes + (minutes == 1 ? " minute" : " minutes"));
        if (remainingSeconds > 0 || parts.isEmpty()) {
            parts.add(remainingSeconds + (remainingSeconds == 1 ? " second" : " seconds"));
        }
        return String.join(", ", parts);
    }

    @Override
    public TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireAdmin(getGroupIdForTask(taskId), userId);

        return TaskMapper.mapToDTO(updateTask(taskId, modifyTaskDTO));
    }

    Task updateTask(Long taskId, ModifyTaskDTO modifyTaskDTO) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));

        var dto = modifyTaskDTO;
        dto.title().ifPresent(task::setTitle);
        dto.maxMembersPerSubmission().ifPresent(task::setMaxMembersPerSubmission);
        dto.dueDate().ifPresent(task::setDueDate);
        dto.approvalMethod().ifPresent(task::setApprovalMethod);
        dto.priority().ifPresent(task::setPriority);
        dto.evidenceType().ifPresent(task::setEvidenceType);
        return taskRepository.save(task);
    }

    @Override
    public void deleteTaskWithUser(Long taskId, Long userId) throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireAdmin(getGroupIdForTask(taskId), userId);
        deleteTask(taskId);
    }

    void deleteTask(Long taskId) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        task.setDeletedAt(new Date());
        taskRepository.save(task);
    }

    @Override
    public Long getGroupIdForTask(Long taskId) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        return task.getGroup().getId();
    }

    @Override
    public TaskSubmissionDTO submitTaskWithUser(Long taskId, TaskSubmissionCreateDTO dto, Long submitterId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException {
        Task task = taskRepository.findByIdForUpdate(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember submitter = groupService.requireMember(groupId, submitterId);

        if (task.getStatus() != TaskStatus.ACTIVE) {
            throw new ConflictException("Cannot submit to a non-active task");
        }

        if (task.getParticipants().size() > task.getMaxParticipants()) {
            throw new ConflictException("The activity participant limit has been exceeded. Evidence was not saved.");
        }

        var pastSubmissions = task.getSubmissions().stream()
                .filter(submission -> submission.getSubmitter().equals(submitter))
                .toList();

        var pendingSubmission = pastSubmissions.stream()
                .filter(submission -> submission.getStatus().equals(TaskSubmissionStatus.PENDING))
                .findFirst();

        if (pendingSubmission.isPresent()) {
            throw new DuplicateSubmissionException(pendingSubmission.get());
        }

        var taskCategory = task.getGroupCategory();
        final var end = Instant.now();

        Duration cooldown = taskCategory.getCooldown();
        Integer maxSubmissions = taskCategory.getMaxSubmissions();
        if (cooldown != null && maxSubmissions != null) {
            var submissionsWithinCooldown =
                    submissionRepository.countSubmissionsByCategoryAndSubmitter_UserIdAndCreatedAtAfter(
                            taskCategory.getName(), submitterId, end.minus(cooldown));

            if (submissionsWithinCooldown >= maxSubmissions) {
                throw new SubmissionCooldownException(
                        "You have reached the maximum number of submissions for this task category within the cooldown period.");
            }
        }

        TaskSubmission submission = new TaskSubmission(
                task, submitter, dto.evidence().type(), dto.evidence().url(), dto.comment());
        TaskSubmission savedSubmission = submissionRepository.save(submission);
        if (savedSubmission.getStatus() == TaskSubmissionStatus.APPROVED && task.distributePoints()) {
            taskRepository.save(task);
        }
        return TaskSubmissionDTO.fromEntity(savedSubmission);
    }

    TaskSubmission submitTask(Task task, TaskSubmissionDTO dto, GroupMember submitter) {
        return submissionRepository.save(new TaskSubmission(
                task, submitter, dto.evidence().type(), dto.evidence().url(), dto.comment()));
    }

    @Override
    public List<HistoricalTaskValuationDTO> getHistoricalTaskValuationsWithUser(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        groupService.requireMember(groupId, userId);
        return historicalTaskValuationRepository.findByTask(task).stream()
                .map(HistoricalTaskValuationDTO::new)
                .toList();
    }

    @Override
    public void createOrUpdateTaskValuation(Long taskId, long value, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        var task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        var groupMember = groupService.requireMember(task.getGroup().getId(), userId);

        if (task.getStatus() != TaskStatus.ACTIVE)
            // TODO use a more specific exception type for this case
            throw new ConflictException("Task valuation can only be created or updated for active tasks.");

        boolean isLastFiveMinutes = Instant.now().atZone(ZoneOffset.UTC).getMinute() >= 55;

        if (isLastFiveMinutes)
            throw new ConflictException(
                    "Task valuation cannot be created or updated in the last 5 minutes of the hour.");

        var taskValuation = task.setValuation(groupMember, value);
        taskValuationRepository.save(taskValuation);
    }

    // TODO change to every hour
    @Scheduled(cron = "50 * * * * *")
    void saveTaskValuationsAtClose() {
        var activeTasks = taskRepository.findAll().stream()
                .filter(task -> task.getStatus() == TaskStatus.ACTIVE)
                .toList();

        for (var task : activeTasks) {
            var historicalValuation = new HistoricalTaskValuation(task, Instant.now(), task.getAverageValuation());
            historicalTaskValuationRepository.save(historicalValuation);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        groupService.requireMember(groupId, userId);
        return submissionRepository.findByTaskId(taskId).stream()
                .map(TaskSubmissionDTO::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, Long reviewerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        TaskSubmission submission = submissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(submissionId));
        Long groupId = submission.getTask().getGroup().getId();
        GroupMember reviewerMember = groupService.requireReviewer(groupId, reviewerId);

        // Validar la regla de negocio de no auto-aprobacion
        if (submission.getSubmitter().equals(reviewerMember)) {
            throw new InsufficientGroupPermissionsException(
                    "A member cannot review nor approve their own task submission");
        }

        // Validar que no se haga una review por la misma persona mas de una vez
        if (reviewRepository.existsBySubmissionIdAndReviewer_UserId(submissionId, reviewerId)) {
            throw new ConflictException("You've already sent a review for this task submission.");
        }

        // Obtener los reviewers elegibles (excluyendo al creador de la task submission)
        List<GroupMember> eligibleReviewers =
                groupMemberRepository
                        .findByGroupIdAndRoleIn(groupId, List.of(GroupRole.ADMIN, GroupRole.REVIEWER))
                        .stream()
                        .filter(member -> !member.equals(submission.getSubmitter()))
                        .toList();

        if (!eligibleReviewers.contains(reviewerMember))
            throw new InsufficientGroupPermissionsException("You are not eligible to review this task submission.");

        TaskReview review = new TaskReview(submission, reviewerMember, dto.result(), dto.comment());
        reviewRepository.save(submission.addReview(review));
        if (submission.getStatus() == TaskSubmissionStatus.APPROVED) {
            Task task = taskRepository
                    .findByIdForUpdate(submission.getTask().getId())
                    .orElseThrow(
                            () -> new NoSuchEntityException(submission.getTask().getId()));
            if (task.distributePoints()) taskRepository.save(task);
        }
        return TaskReviewDTO.fromEntity(review);
    }
}
