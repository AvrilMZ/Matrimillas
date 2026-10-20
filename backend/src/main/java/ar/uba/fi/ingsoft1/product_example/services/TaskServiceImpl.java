package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskMapper;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupCategoryRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskSubmissionRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private static final String HOUSEHOLD_TASKS_CATEGORY = "Tareas del hogar";
    private static final List<String> PREDEFINED_TASKS = List.of("Cocinar", "Lavar la ropa");

    private final TaskRepository taskRepository;
    private final GroupRepository groupRepository;
    private final GroupServiceImpl groupService;
    private final GroupCategoryRepository groupCategoryRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final TaskReviewRepository reviewRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Autowired
    TaskServiceImpl(
            TaskRepository taskRepository,
            GroupRepository groupRepository,
            GroupServiceImpl groupService,
            GroupCategoryRepository groupCategoryRepository,
            TaskSubmissionRepository submissionRepository,
            TaskReviewRepository reviewRepository,
            GroupMemberRepository groupMemberRepository) {
        this.taskRepository = taskRepository;
        this.groupRepository = groupRepository;
        this.groupService = groupService;
        this.groupCategoryRepository = groupCategoryRepository;
        this.submissionRepository = submissionRepository;
        this.reviewRepository = reviewRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    @Override
    public void seedTasksForGroup(Long groupId, String creatorUsername) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        GroupMember creator = group.getMembers().stream()
                .filter(member -> member.getUsername().equals(creatorUsername))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(creatorUsername));
        GroupCategory category = group.getCategories().stream()
                .filter(existing -> existing.getName().equals(HOUSEHOLD_TASKS_CATEGORY))
                .findFirst()
                .orElseGet(() -> group.addCategory(HOUSEHOLD_TASKS_CATEGORY));

        Date dueDate = Date.from(Instant.now().plus(1, ChronoUnit.DAYS));

        taskRepository.saveAll(PREDEFINED_TASKS.stream()
                .map(title -> new Task(
                        group,
                        category,
                        creator,
                        title,
                        1,
                        dueDate,
                        ApprovalMethod.NO_APPROVAL_NEEDED,
                        TaskPriority.MEDIUM,
                        EvidenceType.NONE))
                .toList());
    }

    @Override
    public List<TaskDTO> getTasksForGroupWithUser(Long groupId, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        return getTasksForGroupWithUser(
                groupId, new TaskFilterDTO(null, null, null, null, null, null, null, null), username);
    }

    @Override
    public List<TaskDTO> getTasksForGroupWithUser(Long groupId, TaskFilterDTO filter, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireMember(groupId, username);
        return getTasksForGroup(groupId).stream()
                .filter(task -> filter.title()
                        .map(title -> task.getTitle().toLowerCase().contains(title.toLowerCase()))
                        .orElse(true))
                .filter(task -> filter.categoryName()
                        .map(category -> task.getCategoryName().equalsIgnoreCase(category))
                        .orElse(true))
                .filter(task -> filter.creatorUsername()
                        .map(creator -> task.getCreatorUsername().equalsIgnoreCase(creator))
                        .orElse(true))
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
    public TaskDTO createTaskWithUser(Long groupId, String creatorUsername, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireMember(groupId, creatorUsername);
        return TaskMapper.mapToDTO(createTask(groupId, creatorUsername, createTaskDTO));
    }

    Task createTask(Long groupId, String creatorUsername, CreateTaskDTO createTaskDTO) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        var dto = createTaskDTO;
        var category = group.getCategories().stream()
                .filter(c -> c.getGroup().equals(group) && c.getName().equalsIgnoreCase(dto.categoryName()))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(dto.categoryName()));

        var taskCreator = group.getMembers().stream()
                .filter(m -> m.getUsername().equals(creatorUsername))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(creatorUsername));

        var task = new Task(
                group,
                category,
                taskCreator,
                dto.title(),
                dto.maxMembersPerSubmission(),
                dto.dueDate(),
                dto.approvalMethod(),
                dto.priority(),
                dto.evidenceType());
        return taskRepository.save(task);
    }

    @Override
    public TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        groupService.requireAdmin(getGroupIdForTask(taskId), username);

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
    public void deleteTaskWithUser(Long taskId, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        var task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        var member = groupService.requireMember(task.getGroup().getId(), username);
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
    public Long getGroupIdForTask(Long taskId) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        return task.getGroup().getId();
    }

    @Override
    public TaskSubmissionDTO submitTask(Long taskId, TaskSubmissionCreateDTO dto, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember submitter = groupService.requireMember(groupId, username);
        TaskSubmission submission = new TaskSubmission(
                task, submitter, dto.evidence().type(), dto.evidence().url(), dto.comment());
        return TaskSubmissionDTO.fromEntity(submissionRepository.save(submission));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        groupService.requireMember(groupId, username);
        return submissionRepository.findByTaskId(taskId).stream()
                .map(TaskSubmissionDTO::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, String reviewerUsername)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        TaskSubmission submission = submissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(submissionId));
        Long groupId = submission.getTask().getGroup().getId();
        GroupMember reviewerMember = groupService.requireReviewer(groupId, reviewerUsername);

        // Validar la regla de negocio de no auto-aprobacion
        if (submission.getSubmittedBy().getUsername().equals(reviewerUsername)) {
            throw new InsufficientGroupPermissionsException(
                    "A member cannot review nor approve their own task submission");
        }

        // Validar que no se haga una review por la misma persona mas de una vez
        if (reviewRepository.existsBySubmissionIdAndReviewer_Username(submissionId, reviewerUsername)) {
            throw new ConflictException("You've already sent a review for this task submission.");
        }

        TaskReview review = new TaskReview(submission, reviewerMember, dto.result(), dto.comment());
        submission.getReviews().add(review);
        TaskReview savedReview = reviewRepository.save(review);

        // Obtener los reviewers elegibles (excluyendo al creador de la task submission)
        List<GroupMember> eligibleReviewers =
                groupMemberRepository
                        .findByGroupIdAndRoleIn(groupId, List.of(GroupRole.ADMIN, GroupRole.REVIEWER))
                        .stream()
                        .filter(member -> !member.getUsername()
                                .equals(submission.getSubmittedBy().getUsername()))
                        .toList();

        // Patron Strategy
        submissionRepository.save(submission);
        return TaskReviewDTO.fromEntity(savedReview);
    }

    private void requireTaskBelongsToGroup(Task task, Long groupId) throws NoSuchEntityException {
        if (task.getGroup().getId() == null || !task.getGroup().getId().equals(groupId)) {
            throw new NoSuchEntityException(task.getId());
        }
    }

    @Override
    public TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, String username)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        TaskSubmission appealedSubmission = submissionRepository
                .findById(appealedSubmissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(appealedSubmissionId));
        Long groupId = appealedSubmission.getTask().getGroup().getId();
        groupService.requireMember(groupId, username);

        if (!username.equals(appealedSubmission.getSubmittedBy().getUsername())) {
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

        EvidenceType evidenceType = appealedSubmission.getEvidenceType();
        String evidenceUrl = appealedSubmission.getEvidenceUrl();
        if (dto.evidence() != null) {
            evidenceType = dto.evidence().type();
            evidenceUrl = dto.evidence().url();
        }

        String comment = appealedSubmission.getComment();
        if (dto.comment() != null && !dto.comment().isBlank()) {
            comment = dto.comment();
        }

        TaskSubmission appeal = new TaskSubmission(appealedSubmission, evidenceType, evidenceUrl, comment);
        submissionRepository.save(appeal);
        return TaskSubmissionDTO.fromEntity(appeal);
    }
}
