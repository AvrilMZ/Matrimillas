package ar.uba.fi.ingsoft1.product_example.activities;

import ar.uba.fi.ingsoft1.product_example.groups.Group;
import ar.uba.fi.ingsoft1.product_example.user.User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ActivityServiceImpl implements ActivityService {

    private final ActivityRepository activityRepository;

    public ActivityServiceImpl(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    @Override
    public ActivityDTO create(Long groupId, ActivityCreateDTO dto, Long userId) {
        // TODO: Reemplazar por GroupRepository y UserRespository cuando esten
        //  implementados en main
        Group group = new Group();
        group.setId(groupId);

        User user = new User();
        user.setId(userId);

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
        return activityRepository
                .findByGroupId(groupId)
                .stream()
                .map(ActivityDTO::fromEntity)
                .toList();
    }

    @Override
    public void delete(Long groupId, Long activityId, Long userId) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ActivityNotFoundException(activityId));

        if (activity.getStatus() == ActivityStatus.COMPLETED) {
            throw new ActivityNotDeletableException(activityId);
        }

        // TODO: Reemplazar por búsqueda en GroupRepository cuando ya este creado
        Group group = new Group();
        group.setId(groupId);

        // Solo el creador de la actividad o el creador del grupo pueden borrar
        if (!activity.wasCreatedBy(userId) && !group.wasCreatedBy(userId)) {
            throw new ActivityNotOwnedException(activityId, userId);
        }

        activityRepository.delete(activity);
    }

    @Override
    public List<ActivityDTO> getCatalog() {
        return ActivityCatalog.PREDEFINED;
    }

    @Override
    public void seedCatalogForGroup(Long groupId) {
        Group group = new Group();
        group.setId(groupId);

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