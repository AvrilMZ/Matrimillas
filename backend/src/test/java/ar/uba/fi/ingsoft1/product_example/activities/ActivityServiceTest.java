package ar.uba.fi.ingsoft1.product_example.activities;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.activity.*;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit Tests
 * SCRUM-49: Actividades
 */
public class ActivityServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long ACTIVITY_ID = 10L;
    private static final String ACTIVITY_CREATOR = "user_1";
    private static final String GROUP_CREATOR = "user_2";
    private static final String OTHER_MEMBER = "user_3";

    private ActivityRepository activityRepository;
    private GroupService groupService;
    private UserService userService;

    private ActivityService activityService;

    private Group group;
    private User activityCreator;

    @BeforeEach
    void setup() {
        activityRepository = mock();
        groupService = mock();
        userService = mock();

        activityService = new ActivityServiceImpl(activityRepository, groupService, userService);

        group = new Group("group-01", GROUP_CREATOR);
        activityCreator = new User(ACTIVITY_CREATOR, "user_1", "user_1@test.com", "password", UserRole.USER);

        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
    }

    /**
     * Creates activity belonging to the group:
     *
     * created by ACTIVITY_CREATOR.
     */
    private Activity createActivity(ActivityStatus status) {
        Activity activity = new Activity();
        activity.setName("Cook dinner");
        activity.setStatus(status);
        activity.setGroup(group);
        activity.setCreatedBy(activityCreator);
        return activity;
    }

    /**
     * S-56 | "A completed activity cannot be deleted, neither by its creator nor
     * by the group's admin."
     *
     * Test: The creator tries to delete a COMPLETED activity.
     */
    @Test
    void deleteCompletedActivityFailsAndKeepsActivity() {
        // An already completed activity, created by the same user requesting the deletion
        Activity completedActivity = createActivity(ActivityStatus.COMPLETED);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(completedActivity));

        // Request must fail
        assertThrows(ActivityNotDeletableException.class, () -> activityService.delete(ACTIVITY_ID, ACTIVITY_CREATOR));

        // Activity must not have been deleted
        verify(activityRepository, never()).delete(completedActivity);
    }
}
