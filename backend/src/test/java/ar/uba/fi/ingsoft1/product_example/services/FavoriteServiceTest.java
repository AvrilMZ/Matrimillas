package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.favorite.FavoriteTask;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.favorite.FavoriteTaskDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.FavoriteTaskRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-30: Favorites
 */
class FavoriteServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long OTHER_GROUP_ID = 2L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final Long MEMBER_USER_ID = 1L;
    private static final Long OUTSIDER_USER_ID = 4L;
    private static final Long MEMBER_ID = 10L;
    private static final Long TASK_ID = 100L;
    private static final Long OTHER_GROUP_TASK_ID = 200L;
    private static final Long MISSING_TASK_ID = 999L;

    private FavoriteTaskRepository favoriteRepository;
    private GroupRepository groupRepository;
    private TaskRepository taskRepository;
    private GroupService groupService;

    private FavoriteServiceImpl favoriteService;

    private GroupMember member;
    private Task task;

    @BeforeEach
    void setup() throws Exception {
        favoriteRepository = mock();
        groupRepository = mock();
        taskRepository = mock();
        groupService = mock();

        favoriteService = new FavoriteServiceImpl(favoriteRepository, groupRepository, taskRepository, groupService);

        User user = new User("user_1", "User1", "user1@test.com", "password", UserRole.USER);
        ReflectionTestUtils.setField(user, "id", MEMBER_USER_ID);
        Group group = groupWithId(GROUP_ID, user);
        member = new GroupMember(group, user, GroupRole.ADMIN);
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
        task = taskOf(group, member, TASK_ID, "Lavar la ropa");

        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupService.requireMember(GROUP_ID, MEMBER_USER_ID)).thenReturn(member);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
    }

    private Group groupWithId(Long id, User creator) {
        Group group = new Group("group_" + id, creator);
        ReflectionTestUtils.setField(group, "id", id);
        return group;
    }

    private Task taskOf(Group group, GroupMember creator, Long id, String title) {
        GroupCategory category = group.addCategory("Tareas del hogar");
        Date dueDate = Date.from(Instant.now().plus(1, ChronoUnit.DAYS));
        Task newTask = new Task(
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
                5L);
        ReflectionTestUtils.setField(newTask, "id", id);
        return newTask;
    }

    /* ====== ADD FAVORITE ====== */

    @Test
    void addFavoriteSavesTaskForMember() throws Exception {
        favoriteService.addFavorite(GROUP_ID, TASK_ID, MEMBER_USER_ID);

        ArgumentCaptor<FavoriteTask> saved = ArgumentCaptor.forClass(FavoriteTask.class);
        verify(favoriteRepository).save(saved.capture());
        assertEquals(member, saved.getValue().getMember());
        assertEquals(task, saved.getValue().getTask());
    }

    @Test
    void addFavoriteTwiceDoesNotDuplicate() throws Exception {
        when(favoriteRepository.existsByMemberIdAndTaskId(MEMBER_ID, TASK_ID)).thenReturn(true);

        favoriteService.addFavorite(GROUP_ID, TASK_ID, MEMBER_USER_ID);

        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void addMissingTaskFailsWithNotFound() {
        when(taskRepository.findById(MISSING_TASK_ID)).thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> favoriteService.addFavorite(GROUP_ID, MISSING_TASK_ID, MEMBER_USER_ID));
        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void addTaskOfAnotherGroupFailsWithNotFound() {
        User otherUser = new User("user_9", "User9", "user9@test.com", "password", UserRole.USER);
        Group otherGroup = groupWithId(OTHER_GROUP_ID, otherUser);
        GroupMember otherCreator = new GroupMember(otherGroup, otherUser, GroupRole.ADMIN);
        Task otherTask = taskOf(otherGroup, otherCreator, OTHER_GROUP_TASK_ID, "Cocinar");
        when(taskRepository.findById(OTHER_GROUP_TASK_ID)).thenReturn(Optional.of(otherTask));

        assertThrows(
                TaskNotFoundException.class,
                () -> favoriteService.addFavorite(GROUP_ID, OTHER_GROUP_TASK_ID, MEMBER_USER_ID));
    }

    @Test
    void addDeletedTaskFailsWithNotFound() {
        task.setDeletedAt(new Date());

        assertThrows(
                TaskNotFoundException.class, () -> favoriteService.addFavorite(GROUP_ID, TASK_ID, MEMBER_USER_ID));
    }

    @Test
    void outsiderCannotAddFavorite() throws Exception {
        when(groupService.requireMember(GROUP_ID, OUTSIDER_USER_ID))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> favoriteService.addFavorite(GROUP_ID, TASK_ID, OUTSIDER_USER_ID));
        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void addFavoriteInMissingGroupFailsWithNotFound() {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(
                GroupNotFoundException.class,
                () -> favoriteService.addFavorite(MISSING_GROUP_ID, TASK_ID, MEMBER_USER_ID));
    }

    /* ====== REMOVE FAVORITE ====== */

    @Test
    void removeFavoriteDeletesIt() throws Exception {
        FavoriteTask favorite = new FavoriteTask(member, task);
        when(favoriteRepository.findByMemberIdAndTaskId(MEMBER_ID, TASK_ID)).thenReturn(Optional.of(favorite));

        favoriteService.removeFavorite(GROUP_ID, TASK_ID, MEMBER_USER_ID);

        verify(favoriteRepository).delete(favorite);
    }

    @Test
    void removeNonFavoriteDoesNothing() throws Exception {
        when(favoriteRepository.findByMemberIdAndTaskId(MEMBER_ID, TASK_ID)).thenReturn(Optional.empty());

        favoriteService.removeFavorite(GROUP_ID, TASK_ID, MEMBER_USER_ID);

        verify(favoriteRepository, never()).delete(any());
    }

    /* ====== LIST FAVORITES ====== */

    @Test
    void getFavoritesReturnsTaskData() throws Exception {
        when(favoriteRepository.findByMemberId(MEMBER_ID))
                .thenReturn(List.of(new FavoriteTask(member, task)));

        List<FavoriteTaskDTO> favorites = favoriteService.getFavorites(GROUP_ID, MEMBER_USER_ID);

        assertEquals(1, favorites.size());
        FavoriteTaskDTO favorite = favorites.get(0);
        assertEquals(TASK_ID, favorite.taskId());
        assertEquals("Lavar la ropa", favorite.title());
        assertEquals("Tareas del hogar", favorite.categoryName());
        assertEquals(ApprovalMethod.NO_APPROVAL_NEEDED, favorite.approvalMethod());
        assertEquals(TaskPriority.MEDIUM, favorite.priority());
    }

    @Test
    void getFavoritesWithoutFavoritesReturnsEmptyList() throws Exception {
        when(favoriteRepository.findByMemberId(MEMBER_ID)).thenReturn(List.of());

        assertTrue(favoriteService.getFavorites(GROUP_ID, MEMBER_USER_ID).isEmpty());
    }

    @Test
    void getFavoritesSkipsDeletedTasks() throws Exception {
        task.setDeletedAt(new Date());
        when(favoriteRepository.findByMemberId(MEMBER_ID))
                .thenReturn(List.of(new FavoriteTask(member, task)));

        assertTrue(favoriteService.getFavorites(GROUP_ID, MEMBER_USER_ID).isEmpty());
    }

    @Test
    void outsiderCannotListFavorites() throws Exception {
        when(groupService.requireMember(GROUP_ID, OUTSIDER_USER_ID))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> favoriteService.getFavorites(GROUP_ID, OUTSIDER_USER_ID));
    }
}
