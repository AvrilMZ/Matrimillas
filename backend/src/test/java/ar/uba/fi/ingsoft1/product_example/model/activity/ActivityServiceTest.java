package ar.uba.fi.ingsoft1.product_example.model.activity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Unit Tests
 * SCRUM-49: Activities
 */
class ActivityServiceTest {
    private static final Long ACTIVITY_ID = 10L;
    private static final Long GROUP_ID = 1L;
    private static final String ACTIVITY_NAME = "Cook dinner";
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
    }

    /**
     * Creates activity belonging to the group:
     *
     * created by ACTIVITY_CREATOR.
     */
    private Activity createActivity(ActivityStatus status) {
        Activity activity = new Activity();
        activity.setName(ACTIVITY_NAME);
        activity.setStatus(status);
        activity.setGroup(group);
        activity.setCreatedBy(activityCreator);
        return activity;
    }

    /**
     * Builds a valid creation request. Optional fields are passed as null when not needed.
     */
    private ActivityCreateDTO createRequest(String name, String description, LocalDate deadline) {
        ActivityCreateDTO dto = new ActivityCreateDTO();
        dto.setName(name);
        dto.setDescription(description);
        dto.setDeadline(deadline);
        return dto;
    }

    /**
     * create() looks up the group and the user before building anything,
     * and maps whatever save() returns into the response DTO.
     */
    private void stubSuccessfulCreation() {
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(userService.findByUsername(ACTIVITY_CREATOR)).thenReturn(Optional.of(activityCreator));
        when(activityRepository.save(any(Activity.class))).thenAnswer(call -> call.getArgument(0));
    }

    /* ====== DELETION TESTS - SCRUM-56 ====== */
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

    /**
     * S-56 | "A completed activity cannot be deleted, neither by its creator nor
     * by the group's admin."
     *
     * Test: The group creator tries to delete a COMPLETED activity. Being the admin
     * is not enough: the status check comes first.
     */
    @Test
    void deleteCompletedActivityByGroupCreatorFails() {
        Activity completedActivity = createActivity(ActivityStatus.COMPLETED);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(completedActivity));

        assertThrows(ActivityNotDeletableException.class, () -> activityService.delete(ACTIVITY_ID, GROUP_CREATOR));

        verify(activityRepository, never()).delete(completedActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: A group member that is neither the group creator nor the activity creator tries
     * to delete the activity and fails.
     */
    @Test
    void randomGroupMemberCannotDeleteActivity() {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        // Request must fail
        assertThrows(ActivityNotOwnedException.class, () -> activityService.delete(ACTIVITY_ID, OTHER_MEMBER));

        // Activity must not have been deleted
        verify(activityRepository, never()).delete(currentActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: The group creator deletes an activity created by someone else and succeeds.
     */
    @Test
    void groupCreatorCanDeleteActivity() throws Exception {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        activityService.delete(ACTIVITY_ID, GROUP_CREATOR);

        // Activity must have been deleted
        verify(activityRepository).delete(currentActivity);
    }

    /**
     * S-56 | "Only the group's admin or the activity's creator are able
     * to delete the activity"
     *
     * Test: The group creator deletes an activity created by someone else and succeeds.
     */
    @Test
    void activityCreatorCanDeleteOwnActivity() throws Exception {
        Activity currentActivity = createActivity(ActivityStatus.ACTIVE);
        when(activityRepository.findById(ACTIVITY_ID)).thenReturn(Optional.of(currentActivity));

        activityService.delete(ACTIVITY_ID, ACTIVITY_CREATOR);

        // Activity must have been deleted
        verify(activityRepository).delete(currentActivity);
    }
}
