package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.activity.strategy.ApprovalStrategy;
import ar.uba.fi.ingsoft1.product_example.model.activity.strategy.ApprovalStrategyFactory;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityServiceImpl implements ActivityService {

    private final ActivityRepository activityRepository;
    private final GroupService groupService;
    private final UserService userService;
    private final TaskSubmissionRepository submissionRepository;
    private final TaskReviewRepository reviewRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final ApprovalStrategyFactory approvalStrategyFactory;

    public ActivityServiceImpl(
            ActivityRepository activityRepository,
            GroupService groupService,
            UserService userService,
            TaskSubmissionRepository submissionRepository,
            TaskReviewRepository reviewRepository,
            GroupMemberRepository groupMemberRepository,
            ApprovalStrategyFactory approvalStrategyFactory) {
        this.activityRepository = activityRepository;
        this.groupService = groupService;
        this.userService = userService;
        this.submissionRepository = submissionRepository;
        this.reviewRepository = reviewRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.approvalStrategyFactory = approvalStrategyFactory;
    }

    @Override
    @Transactional
    public ActivityDTO create(Long groupId, ActivityCreateDTO dto, String username)
            throws GroupNotFoundException, UserNotFoundException, MissingPermissionsException {
        Group group = groupService.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireMember(groupId, username);
        User user = userService.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));

        Activity activity = new Activity();
        activity.setName(dto.getName());
        activity.setDescription(dto.getDescription());
        activity.setDeadline(dto.getDeadline());
        activity.setStatus(ActivityStatus.ACTIVE);
        activity.setPredefined(false);
        activity.setCreatedAt(LocalDateTime.now());
        activity.setGroup(group);
        activity.setCreatedBy(user);

        if (dto.getApprovalMode() != null) {
            activity.setApprovalMode(dto.getApprovalMode());
        }

        Activity saved = activityRepository.save(activity);
        return ActivityDTO.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityDTO> listByGroup(Long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        if (!groupService.findById(groupId).isPresent()) {
            throw new GroupNotFoundException(groupId);
        }
        groupService.requireMember(groupId, username);
        return activityRepository.findByGroupId(groupId).stream()
                .map(ActivityDTO::fromEntity)
                .toList();
    }

    @Override
    public void delete(Long groupId, Long activityId, String username)
            throws ActivityNotFoundException, ActivityNotOwnedException, ActivityNotDeletableException,
                    GroupNotFoundException, MissingPermissionsException {
        GroupMember member = groupService.requireMember(groupId, username);

        Activity activity =
                activityRepository.findById(activityId).orElseThrow(() -> new ActivityNotFoundException(activityId));
        if (activity.getGroup().getId() == null || !activity.getGroup().getId().equals(groupId)) {
            throw new ActivityNotFoundException(activityId);
        }

        if (activity.getStatus() == ActivityStatus.COMPLETED) {
            throw new ActivityNotDeletableException(activityId);
        }
        if (!activity.wasCreatedBy(username) && !member.canManageGroup()) {
            throw new ActivityNotOwnedException(activityId, username);
        }

        activityRepository.delete(activity);
    }

    @Override
    public List<ActivityDTO> getCatalog() {
        return ActivityCatalog.PREDEFINED;
    }

    @Override
    @Transactional
    public void seedCatalogForGroup(Long groupId) throws GroupNotFoundException {
        Group group = groupService.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        ActivityCatalog.PREDEFINED.forEach(dto -> {
            Activity activity = new Activity();
            activity.setName(dto.getName());
            activity.setDescription(dto.getDescription());
            activity.setStatus(ActivityStatus.ACTIVE);
            activity.setPredefined(true);
            activity.setCreatedAt(LocalDateTime.now());
            activity.setGroup(group);
            activityRepository.save(activity);
        });
    }

    @Override
    @Transactional
    public TaskSubmissionDTO submitTask(Long groupId, Long activityId, TaskSubmissionCreateDTO dto, String username)
            throws GroupNotFoundException, ActivityNotFoundException, UserNotFoundException,
                    MissingPermissionsException {
        groupService.requireMember(groupId, username);
        Activity activity =
                activityRepository.findById(activityId).orElseThrow(() -> new ActivityNotFoundException(activityId));

        if (!activity.getGroup().getId().equals(groupId)) {
            throw new ActivityNotFoundException(activityId);
        }

        User user = userService.findByUsername(username).orElseThrow(() -> new UserNotFoundException(username));

        TaskSubmission submission = new TaskSubmission(
                activity, user, dto.evidence().type(), dto.evidence().url(), dto.comment());
        submission.setStatus(TaskSubmissionStatus.PENDING); // Toda task submission inicia en PENDING

        activity.addSubmission(submission);
        TaskSubmission saved = submissionRepository.save(submission);
        return TaskSubmissionDTO.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskSubmissionDTO> getSubmissionsByActivity(Long groupId, Long activityId, String username)
            throws GroupNotFoundException, ActivityNotFoundException, MissingPermissionsException {
        groupService.requireMember(groupId, username);
        if (!activityRepository.existsById(activityId)) {
            throw new ActivityNotFoundException(activityId);
        }
        return submissionRepository.findByActivityId(activityId).stream()
                .map(TaskSubmissionDTO::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TaskReviewDTO reviewSubmission(
            Long groupId, Long submissionId, TaskReviewCreateDTO dto, String reviewerUsername)
            throws GroupNotFoundException, TaskSubmissionNotFoundException, MissingPermissionsException,
                    ConflictException {

        // Validar que el que hace la review tiene rol de Reviewer o Admin
        GroupMember reviewerMember = groupService.requireReviewer(groupId, reviewerUsername);

        TaskSubmission submission = submissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(submissionId));

        Activity activity = submission.getActivity();
        if (!activity.getGroup().getId().equals(groupId)) {
            throw new TaskSubmissionNotFoundException(submissionId);
        }

        // Validar la regla de negocio de no auto-aprobacion
        if (submission.getSubmittedBy().getUsername().equals(reviewerUsername)) {
            throw new InsufficientGroupPermissionsException(
                    "A member cannot review nor approve their own task submission");
        }

        // Validar que no se haga una review por la misma persona mas de una vez
        if (reviewRepository.existsBySubmissionIdAndReviewerUsername(submissionId, reviewerUsername)) {
            throw new ConflictException("You've already sent a review for this task submission.");
        }

        TaskReview review = new TaskReview(submission, reviewerMember, dto.result(), dto.comment());
        submission.addReview(review);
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
        ApprovalStrategy strategy = approvalStrategyFactory.getStrategy(activity.getApprovalMode());
        strategy.evaluate(submission, savedReview, eligibleReviewers);

        submissionRepository.save(submission);
        return TaskReviewDTO.fromEntity(savedReview);
    }
}
