package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.task.*;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.*;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.TaskValuation;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.services.repositories.*;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private static final String HOUSEHOLD_TASKS_CATEGORY = "Tareas del hogar";
    private static final List<String> PREDEFINED_TASKS = List.of("Cocinar", "Lavar la ropa");

    private final TaskRepository taskRepository;
    private final GroupRepository groupRepository;
    private final GroupService groupService;
    private final TaskSubmissionRepository submissionRepository;
    private final TaskReviewRepository reviewRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final TaskValuationRepository taskValuationRepository;
    private final HistoricalTaskValuationRepository historicalTaskValuationRepository;
    private final FileService fileService;
    private final TaskParticipantRepository taskParticipantRepository;
    private final PointMovementService pointMovementService;
    private final BonusRuleRepository bonusRuleRepository;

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
                        null,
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
        GroupMember requester = groupService.requireMember(groupId, userId);
        Optional<GroupMember> creator = filter.creatorUsername()
                .flatMap(username -> groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(groupId, username));
        List<BonusRule> activeBonusRules = bonusRuleRepository.findAllByGroupIdAndActiveTrue(groupId);
        Instant now = Instant.now();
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
                        .map(type -> task.getEvidenceType().orElse(null) == type)
                        .orElse(true))
                .filter(task -> filter.dueDateFrom()
                        .map(date -> !task.getDueDate().before(Date.from(date)))
                        .orElse(true))
                .filter(task -> filter.dueDateTo()
                        .map(date -> !task.getDueDate().after(Date.from(date)))
                        .orElse(true))
                .map(task -> TaskMapper.mapToDTO(task, buildBonusPreview(task, requester, activeBonusRules, now)))
                .toList();
    }

    List<Task> getTasksForGroup(Long groupId) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        return taskRepository.findAllByGroupAndDeletedAtIsNull(group);
    }

    @Override
    public TaskDTO createTaskWithUser(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        GroupMember creator = groupService.requireMember(groupId, creatorId);
        return mapToDtoWithBonusPreview(createTask(groupId, creatorId, createTaskDTO), creator);
    }

    Task createTask(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        var dto = createTaskDTO;
        var category = group.getCategories().stream()
                .filter(c -> c.getGroup().equals(group) && c.getName().equalsIgnoreCase(dto.categoryName()))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(dto.categoryName()));

        var taskCreator = group.getMembers().stream()
                .filter(m -> m.getUser().getId().equals(creatorId))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(creatorId));

        taskCreator = groupMemberRepository
                .findByIdForUpdate(taskCreator.getId())
                .orElseThrow(() -> new NoSuchEntityException(creatorId));

        if (dto.approvalMethod() == ApprovalMethod.NO_APPROVAL_NEEDED && !taskCreator.canManageGroup()) {
            throw new InsufficientGroupPermissionsException(
                    "Only group admins can create tasks that do not require approval.");
        }

        var participantUsernames = dto.participantUsernames() == null
                ? List.<String>of()
                : dto.participantUsernames().stream().distinct().toList();
        int maxParticipants =
                dto.maxParticipants() == null ? Math.max(1, participantUsernames.size()) : dto.maxParticipants();
        if (participantUsernames.size() > maxParticipants) {
            throw new ConflictException("Maximum participants must be at least the number of selected participants.");
        }

        long initialValue = dto.initialValue() == null ? 5L : dto.initialValue();
        var task = new Task(
                group,
                category,
                taskCreator,
                dto.title(),
                dto.maxMembersPerSubmission(),
                maxParticipants,
                dto.dueDate(),
                dto.approvalMethod(),
                dto.priority(),
                dto.evidenceType().orElse(null),
                initialValue);

        for (String username : participantUsernames) {
            var participant = groupMemberRepository
                    .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                    .orElseThrow(() -> new NoSuchEntityException(username));
            participant = groupMemberRepository
                    .findByIdForUpdate(participant.getId())
                    .orElseThrow(() -> new NoSuchEntityException(username));
            ensureCategoryCooldownElapsed(category, participant);
            if (!task.addParticipant(participant)) {
                throw new ConflictException("This activity has reached its maximum participant capacity.");
            }
        }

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

        GroupMember target = assigner;
        if (username != null && !username.equals(assigner.getUser().getUsername())) {
            if (!task.getCreator().getId().equals(assigner.getId())) {
                throw new MissingPermissionsException("Only the activity creator can assign another participant.");
            }
            target = groupMemberRepository
                    .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                    .orElseThrow(() -> new NoSuchEntityException(username));
        }

        final GroupMember resolvedTarget = target;
        boolean alreadyAssigned = task.getParticipants().stream()
                .anyMatch(member -> member.getId().equals(resolvedTarget.getId()));
        if (alreadyAssigned) {
            return mapToDtoWithBonusPreview(task, assigner);
        }

        GroupMember targetParticipant = groupMemberRepository
                .findByIdForUpdate(resolvedTarget.getId())
                .orElseThrow(() -> new NoSuchEntityException(
                        username != null ? username : resolvedTarget.getUser().getUsername()));
        ensureCategoryCooldownElapsed(task.getGroupCategory(), targetParticipant);
        if (!task.addParticipant(targetParticipant)) {
            throw new ConflictException("This activity has reached its maximum participant capacity.");
        }
        return mapToDtoWithBonusPreview(taskRepository.save(task), assigner);
    }

    private void ensureCategoryCooldownElapsed(GroupCategory category, GroupMember participant)
            throws ConflictException {
        var cooldownOpt = category.getCooldown();
        if (cooldownOpt.isEmpty()) {
            return;
        }

        Duration cooldown = cooldownOpt.get();
        if (cooldown.isZero() || cooldown.isNegative()) {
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
        if (days > 0) {
            parts.add(days + (days == 1 ? " day" : " days"));
        }
        if (hours > 0) {
            parts.add(hours + (hours == 1 ? " hour" : " hours"));
        }
        if (minutes > 0) {
            parts.add(minutes + (minutes == 1 ? " minute" : " minutes"));
        }
        if (remainingSeconds > 0 || parts.isEmpty()) {
            parts.add(remainingSeconds + (remainingSeconds == 1 ? " second" : " seconds"));
        }
        return String.join(", ", parts);
    }

    @Override
    public TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember admin = groupService.requireAdmin(getGroupIdForTask(taskId), userId);

        return mapToDtoWithBonusPreview(updateTask(taskId, modifyTaskDTO), admin);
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
        var task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        var member = groupService.requireMember(task.getGroup().getId(), userId);
        if (!member.isAdmin() && !task.getCreator().equals(member)) {
            throw new MissingPermissionsException("Only group admins can delete tasks.");
        }
        deleteTask(task);
    }

    void deleteTask(Task task) {
        task.setDeletedAt(new Date());
        taskRepository.save(task);
    }

    @Override
    public Long getTaskIdForSubmission(Long submissionId) throws NoSuchEntityException {
        var submission =
                submissionRepository.findById(submissionId).orElseThrow(() -> new NoSuchEntityException(submissionId));
        return submission.getTask().getId();
    }

    @Override
    public Long getGroupIdForTask(Long taskId) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        return task.getGroup().getId();
    }

    @Override
    public TaskSubmissionDTO submitTaskWithUser(Long taskId, TaskSubmissionCreateDTO dto, Long submitterId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException,
                    InvalidEvidenceException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember submitter = groupService.requireMember(groupId, submitterId);

        if (task.getStatus() != TaskStatus.ACTIVE) {
            throw new ConflictException("Cannot submit to a non-active task");
        }

        if (task.getParticipants().isEmpty()) {
            throw new ConflictException("This activity has no participants yet.");
        }

        boolean isParticipant = task.getParticipants().stream()
                .anyMatch(participant -> participant.getId().equals(submitter.getId()));
        if (!isParticipant) {
            throw new MissingPermissionsException("Only participants can submit this activity.");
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

        if (taskCategory.isCooldownEnabled()) {
            var cooldown = taskCategory.getCooldown().get();
            var maxSubmissions = taskCategory.getMaxSubmissions().get();
            var submissionsWithinCooldown =
                    submissionRepository.countSubmissionsByCategoryAndSubmitter_UserIdAndCreatedAtAfter(
                            taskCategory.getName(), submitterId, end.minus(cooldown));

            if (submissionsWithinCooldown >= maxSubmissions) {
                throw new SubmissionCooldownException(
                        "You have reached the maximum number of submissions for this task category within the cooldown period.");
            }
        }

        String evidenceFilename = null;
        if (task.getEvidenceType().isPresent()) {
            if (dto.file() == null || dto.file().isEmpty())
                throw new InvalidEvidenceException("Evidence file is required for this task");
            evidenceFilename =
                    createEvidenceFilename(dto.file(), task.getEvidenceType().get());
        }

        TaskSubmission submission = new TaskSubmission(task, submitter, null, dto.comment());

        if (submission.getEligibleReviewers().isEmpty()
                && task.getApprovalMethod() != ApprovalMethod.NO_APPROVAL_NEEDED) {
            throw new ConflictException(
                    "There are no members who can review this submission. Assign a reviewer or set the task to require no approval.");
        }

        submission = submissionRepository.save(submission);

        if (evidenceFilename != null) {
            String evidenceUrl = fileService.storeFile(
                    dto.file(), "submissions/%d/evidence".formatted(submission.getId()), evidenceFilename);
            submission.setEvidenceUrl(evidenceUrl);
        }

        distributePointsIfApproved(submission);
        return TaskSubmissionDTO.fromEntity(submission);
    }

    void distributePointsIfApproved(TaskSubmission submission) throws ConflictException {
        Task task = submission.getTask();
        if (submission.getStatus() != TaskSubmissionStatus.APPROVED || task.isPointsDistributed()) {
            return;
        }

        if (task.getParticipantAssignments().isEmpty()) {
            throw new ConflictException("Cannot distribute points because the activity has no participants.");
        }

        double totalPoints = task.getValuation();
        double pointsPerParticipant =
                totalPoints / task.getParticipantAssignments().size();
        List<BonusRule> activeBonusRules = bonusRuleRepository.findAllByGroupIdAndActiveTrue(
                task.getGroup().getId());
        for (TaskParticipant participant : task.getParticipantAssignments()) {
            var finalPointsAwarded = applyBonuses(activeBonusRules, submission, pointsPerParticipant);
            participant.setPointsAwarded(finalPointsAwarded);
            participant.getParticipant().getUser().credit(finalPointsAwarded);
            participant
                    .getParticipant()
                    .addPointMovement(
                            PointMovementType.TASK,
                            "Task approved: " + task.getTitle(),
                            "Task \"" + task.getTitle() + "\" was approved and you earned " + finalPointsAwarded
                                    + " points.",
                            finalPointsAwarded);
        }

        task.markPointsDistributed();
        taskRepository.save(task);
    }

    private double applyBonuses(List<BonusRule> bonusRules, TaskSubmission submission, double basePoints) {
        for (BonusRule bonusRule : bonusRules) {
            if (Boolean.TRUE.equals(bonusRule.getActive()) && bonusRule.meetsConditionForBonus(submission))
                basePoints = bonusRule.getAction().apply(basePoints, bonusRule.getValue());
        }
        return basePoints;
    }

    private TaskDTO mapToDtoWithBonusPreview(Task task, GroupMember requester) {
        List<BonusRule> activeBonusRules = bonusRuleRepository.findAllByGroupIdAndActiveTrue(
                task.getGroup().getId());
        return TaskMapper.mapToDTO(task, buildBonusPreview(task, requester, activeBonusRules, Instant.now()));
    }

    private TaskBonusPreviewDTO buildBonusPreview(
            Task task, GroupMember requester, List<BonusRule> activeBonusRules, Instant now) {
        List<BonusRule> taskBonusRules = activeBonusRules.stream()
                .filter(rule -> rule.appliesToTask(task))
                .toList();
        List<BonusRule> appliedRules = taskBonusRules.stream()
                .filter(rule -> rule.wouldApplyTo(requester, task, now))
                .toList();

        double finalValue = task.getValuation();
        for (BonusRule rule : appliedRules) {
            finalValue = rule.getAction().apply(finalValue, rule.getValue());
        }

        return new TaskBonusPreviewDTO(
                task.getValuation(),
                finalValue,
                !taskBonusRules.isEmpty(),
                appliedRules.stream().map(BonusRule::getName).toList());
    }

    private String createEvidenceFilename(MultipartFile file, EvidenceType evidenceType)
            throws InvalidEvidenceException {
        String originalFilename =
                StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());

        if (originalFilename.isBlank() || originalFilename.contains("..")) {
            throw new InvalidEvidenceException("Invalid evidence file name");
        }
        if (!evidenceType.isValidEvidence(Path.of(originalFilename))) {
            throw new InvalidEvidenceException("File type is not valid for evidence type " + evidenceType.name());
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1);
        return UUID.randomUUID() + "." + extension;
    }

    TaskSubmission submitTask(Task task, TaskSubmissionDTO dto, GroupMember submitter) {
        return submissionRepository.save(new TaskSubmission(task, submitter, dto.evidenceUrl(), dto.comment()));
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
            var currentValuation = task.getValuations().stream()
                    .mapToLong(TaskValuation::getScore)
                    .average()
                    .orElse(task.getValuation());

            historicalTaskValuationRepository.save(task.addHistoricalValuation(Instant.now(), currentValuation));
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

        // Solo se pueden revisar entregas pendientes
        if (submission.getStatus() != TaskSubmissionStatus.PENDING) {
            throw new ConflictException("This task submission has already been resolved.");
        }

        var reviewerUsername = reviewerMember.getUser().getUsername();

        List<GroupMember> eligibleReviewers = submission.getEligibleReviewers();

        // Solo pueden revisar los reviewers elegibles para esta entrega
        boolean isEligible = eligibleReviewers.stream()
                .anyMatch(member -> member.getUser().getUsername().equals(reviewerUsername));

        if (!isEligible) {
            throw new InsufficientGroupPermissionsException("You are not allowed to review this task submission.");
        }

        // Validar que no se haga una review por la misma persona mas de una vez
        if (reviewRepository.existsBySubmissionIdAndReviewer_UserId(submissionId, reviewerId)) {
            throw new ConflictException("You've already sent a review for this task submission.");
        }

        TaskReview review = new TaskReview(submission, reviewerMember, dto.result(), dto.comment());
        submission.getReviews().add(review);
        TaskReview savedReview = reviewRepository.save(review);
        submissionRepository.save(submission);
        if (submission.getStatus() == TaskSubmissionStatus.APPROVED) {
            distributePointsIfApproved(submission);
        }
        return TaskReviewDTO.fromEntity(savedReview);
    }

    @Override
    public TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, InvalidEvidenceException {
        TaskSubmission appealedSubmission = submissionRepository
                .findById(appealedSubmissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(appealedSubmissionId));
        Long groupId = appealedSubmission.getTask().getGroup().getId();
        var member = groupService.requireMember(groupId, userId);

        if (!member.getUser()
                .getUsername()
                .equals(appealedSubmission.getSubmitter().getUser().getUsername())) {
            throw new MissingPermissionsException("Only the submitter can appeal for this task submission.");
        }

        if (appealedSubmission.getStatus() != TaskSubmissionStatus.REJECTED) {
            throw new ConflictException("You cannot appeal for a non rejected submission.");
        }

        if (appealedSubmission.getAppealOf() != null) {
            throw new ConflictException("The rejection of an appeal is final.");
        }

        if (submissionRepository.existsByAppealOfId(appealedSubmissionId)) {
            throw new ConflictException("You have already appealed for this task submission.");
        }

        Task task = appealedSubmission.getTask();
        boolean hasNewFile = dto.file() != null && !dto.file().isEmpty();

        String evidenceFilename = null;
        if (hasNewFile) {
            if (task.getEvidenceType().isEmpty()) {
                throw new InvalidEvidenceException("This task does not accept evidence files.");
            }
            evidenceFilename =
                    createEvidenceFilename(dto.file(), task.getEvidenceType().get());
        }

        String comment = appealedSubmission.getComment();
        if (dto.comment() != null && !dto.comment().isBlank()) {
            comment = dto.comment();
        }

        TaskSubmission appeal = submissionRepository.save(
                new TaskSubmission(appealedSubmission, appealedSubmission.getEvidenceUrl(), comment));

        if (hasNewFile) {
            String evidenceUrl = fileService.storeFile(
                    dto.file(), "submissions/%d/evidence".formatted(appeal.getId()), evidenceFilename);
            appeal.setEvidenceUrl(evidenceUrl);
        }

        return TaskSubmissionDTO.fromEntity(appeal);
    }
}
