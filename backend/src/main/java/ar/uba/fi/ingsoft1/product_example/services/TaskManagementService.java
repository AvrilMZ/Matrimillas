package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.schemas.common.PagedResponse;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskManagementService {

    private static final String HOUSEHOLD_TASKS_CATEGORY = "Tareas del hogar";
    private static final List<String> PREDEFINED_TASKS = List.of("Cocinar", "Lavar la ropa");
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final Sort MOST_RECENT_FIRST =
            Sort.by(Sort.Direction.DESC, "postedDate").and(Sort.by(Sort.Direction.DESC, "id"));

    private final TaskRepository taskRepository;
    private final GroupRepository groupRepository;
    private final GroupService groupService;
    private final GroupMemberRepository groupMemberRepository;
    private final TaskParticipationService taskParticipationService;
    private final TaskBonusService taskBonusService;
    private final TaskDtoAssembler taskDtoAssembler;

    @Transactional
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

        Date dueDate = ArgentinaTime.dateAtEndOfDay(ArgentinaTime.today().plus(1, ChronoUnit.DAYS));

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

    @Transactional(readOnly = true)
    public PagedResponse<TaskDTO> getTasksForGroupWithUser(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return getTasksForGroupWithUser(
                groupId,
                new TaskFilterDTO(null, null, null, null, null, null, null, null),
                userId,
                0,
                DEFAULT_PAGE_SIZE);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TaskDTO> getTasksForGroupWithUser(
            Long groupId, TaskFilterDTO filter, Long userId, int page, int size)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember requester = groupService.requireMember(groupId, userId);
        groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));

        Long creatorMemberId = filter.creatorUsername()
                .map(username -> groupMemberRepository
                        .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                        .map(GroupMember::getId)
                        .orElse(-1L)) // a username that is not an active member yields an empty page
                .orElse(null);

        Date dueDateFrom = filter.dueDateFrom()
                .map(date -> Date.from(ArgentinaTime.startOfDay(date)))
                .orElse(null);
        Date dueDateTo = filter.dueDateTo()
                .map(date -> Date.from(ArgentinaTime.endOfDay(date)))
                .orElse(null);

        Pageable pageable = PageRequest.of(page, size, MOST_RECENT_FIRST);
        List<BonusRule> activeBonusRules = taskBonusService.getActiveRulesForGroup(groupId);
        Instant now = Instant.now();

        Specification<Task> specification = taskSpecification(groupId, filter, creatorMemberId, dueDateFrom, dueDateTo);
        Page<TaskDTO> tasks = taskRepository
                .findAll(specification, pageable)
                .map(task -> taskDtoAssembler.toDto(task, requester, activeBonusRules, now));

        return PagedResponse.from(tasks);
    }

    private Specification<Task> taskSpecification(
            Long groupId, TaskFilterDTO filter, Long creatorMemberId, Date dueDateFrom, Date dueDateTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.<Group>get("group").<Long>get("id"), groupId));
            predicates.add(cb.isNull(root.get("deletedAt")));

            filter.title()
                    .ifPresent(title -> predicates.add(
                            cb.like(cb.lower(root.<String>get("title")), "%" + title.toLowerCase(Locale.ROOT) + "%")));
            filter.categoryName()
                    .ifPresent(category -> predicates.add(cb.equal(
                            cb.lower(root.<GroupCategory>get("groupCategory").<String>get("name")),
                            category.toLowerCase(Locale.ROOT))));
            if (creatorMemberId != null) {
                predicates.add(cb.equal(root.<GroupMember>get("creator").<Long>get("id"), creatorMemberId));
            }
            filter.priority()
                    .ifPresent(priority -> predicates.add(cb.equal(root.<TaskPriority>get("priority"), priority)));
            filter.approvalMethod()
                    .ifPresent(method -> predicates.add(cb.equal(root.<ApprovalMethod>get("approvalMethod"), method)));
            filter.evidenceType().ifPresent(type -> predicates.add(cb.isMember(type, evidenceTypes(root))));
            if (dueDateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Date>get("dueDate"), dueDateFrom));
            }
            if (dueDateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<Date>get("dueDate"), dueDateTo));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    @SuppressWarnings("unchecked")
    private Expression<Collection<EvidenceType>> evidenceTypes(Root<Task> root) {
        return (Expression<Collection<EvidenceType>>) (Expression<?>) root.get("evidenceTypes");
    }

    @Transactional
    public TaskDTO createTaskWithUser(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        GroupMember creator = groupService.requireMember(groupId, creatorId);
        return taskDtoAssembler.toDto(createTask(groupId, creatorId, createTaskDTO), creator);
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
        Set<EvidenceType> evidenceTypes = dto.evidenceTypes() == null ? Set.of() : new HashSet<>(dto.evidenceTypes());
        boolean evidenceRequired = Boolean.TRUE.equals(dto.evidenceRequired());
        if (evidenceRequired && evidenceTypes.isEmpty()) {
            throw new ConflictException("Evidence cannot be required when no evidence types are selected.");
        }
        var task = new Task(
                group,
                category,
                taskCreator,
                dto.title(),
                dto.maxMembersPerSubmission() == null ? 1 : dto.maxMembersPerSubmission(),
                maxParticipants,
                ArgentinaTime.dateAtEndOfDay(dto.dueDate()),
                dto.approvalMethod(),
                dto.priority(),
                evidenceTypes,
                evidenceRequired,
                initialValue);

        for (String username : participantUsernames) {
            var participant = groupMemberRepository
                    .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                    .orElseThrow(() -> new NoSuchEntityException(username));
            participant = groupMemberRepository
                    .findByIdForUpdate(participant.getId())
                    .orElseThrow(() -> new NoSuchEntityException(username));
            taskParticipationService.addParticipantToTask(task, participant);
        }

        return taskRepository.save(task);
    }

    @Transactional
    public TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember admin = groupService.requireAdmin(getGroupIdForTask(taskId), userId);

        return taskDtoAssembler.toDto(updateTask(taskId, modifyTaskDTO), admin);
    }

    Task updateTask(Long taskId, ModifyTaskDTO modifyTaskDTO) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));

        var dto = modifyTaskDTO;
        dto.title().ifPresent(task::setTitle);
        dto.maxMembersPerSubmission().ifPresent(task::setMaxMembersPerSubmission);
        dto.dueDate().ifPresent(date -> task.setDueDate(ArgentinaTime.dateAtEndOfDay(date)));
        dto.approvalMethod().ifPresent(task::setApprovalMethod);
        dto.priority().ifPresent(task::setPriority);
        dto.evidenceTypes().ifPresent(types -> task.setEvidenceTypes(new HashSet<>(types)));
        dto.evidenceRequired().ifPresent(task::setEvidenceRequired);
        return taskRepository.save(task);
    }

    @Transactional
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

    @Transactional(readOnly = true)
    public Long getGroupIdForTask(Long taskId) throws NoSuchEntityException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        return task.getGroup().getId();
    }
}
