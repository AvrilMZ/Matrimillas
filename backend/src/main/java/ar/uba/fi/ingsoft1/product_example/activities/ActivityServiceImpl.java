package ar.uba.fi.ingsoft1.product_example.activities;

import ar.uba.fi.ingsoft1.product_example.groups.Group;
import ar.uba.fi.ingsoft1.product_example.groups.GroupService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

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
    public ActivityDTO create(Long groupId, ActivityCreateDTO dto, String username) {
        Group group = groupService.findById(groupId);
        User user = userService.findByUsername(username);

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
    public List<ActivityDTO> listByGroup(Long groupId) {
        return activityRepository.findByGroupId(groupId).stream()
                .map(ActivityDTO::fromEntity)
                .toList();
    }

    @Override
    public void delete(Long groupId, Long activityId, String username) {
        Activity activity =
                activityRepository.findById(activityId).orElseThrow(() -> new ActivityNotFoundException(activityId));

        Group group = groupService.findById(groupId);

        if (activity.getStatus() == ActivityStatus.COMPLETED) {
            throw new ActivityNotDeletableException(activityId);
        }

        if (!activity.wasCreatedBy(username) && !group.wasCreatedBy(username)) {
            throw new ActivityNotOwnedException(activityId, username);
        }

        activityRepository.delete(activity);
    }

    @Override
    public List<ActivityDTO> getCatalog() {
        return ActivityCatalog.PREDEFINED;
    }

    @Override
    public void seedCatalogForGroup(Long groupId) {
        Group group = groupService.findById(groupId);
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
