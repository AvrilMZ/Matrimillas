package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityServiceImpl implements ActivityService {

    private final ActivityRepository activityRepository;
    private final GroupService groupService;
    private final UserService userService;

    public ActivityServiceImpl(
            ActivityRepository activityRepository, GroupService groupService, UserService userService) {
        this.activityRepository = activityRepository;
        this.groupService = groupService;
        this.userService = userService;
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
        Activity activity =
                activityRepository.findById(activityId).orElseThrow(() -> new ActivityNotFoundException(activityId));
        if (activity.getGroup().getId() == null || !activity.getGroup().getId().equals(groupId)) {
            throw new ActivityNotFoundException(activityId);
        }

        if (activity.getStatus() == ActivityStatus.COMPLETED) {
            throw new ActivityNotDeletableException(activityId);
        }

        GroupMember member = groupService.requireMember(groupId, username);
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
}
