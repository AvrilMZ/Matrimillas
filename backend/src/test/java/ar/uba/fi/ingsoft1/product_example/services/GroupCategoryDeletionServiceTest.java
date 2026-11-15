package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-109: Group category deletion
 *
 * Repositories and the group service are mocked; groups, categories and tasks are real objects.
 */
class GroupCategoryDeletionServiceTest {

    private static final long GROUP_ID = 1L;
    private static final long MISSING_GROUP_ID = 99L;
    private static final Long ADMIN_ID = 10L;
    private static final Long MEMBER_ID = 20L;
    private static final String CLEANING = "Limpieza";
    private static final String UNCATEGORIZED = "Sin categoria";

    private GroupRepository groupRepository;
    private TaskRepository taskRepository;
    private GroupService groupService;
    private GroupCategoryDeletionService deletionService;

    private Group group;
    private GroupMember admin;
    private GroupCategory cleaning;

    @BeforeEach
    void setup() throws Exception {
        groupRepository = mock();
        taskRepository = mock();
        groupService = mock();
        deletionService = new GroupCategoryDeletionServiceImpl(groupRepository, taskRepository, groupService);

        group = new Group("Casa", mock(User.class));
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        admin = group.addMember(mock(User.class), GroupRole.ADMIN);
        cleaning = group.addCategory(CLEANING);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());
        when(groupService.requireAdmin(GROUP_ID, ADMIN_ID)).thenReturn(admin);
        when(groupService.requireAdmin(GROUP_ID, MEMBER_ID))
                .thenThrow(new InsufficientGroupPermissionsException("Only the admin can do this action"));
    }

    private Task taskIn(GroupCategory category, long daysUntilDue) {
        Date dueDate = Date.from(Instant.now().plus(daysUntilDue, ChronoUnit.DAYS));
        Task task = new Task(
                group,
                category,
                admin,
                "Barrer",
                1,
                1,
                Date.from(Instant.now().plus(1, ChronoUnit.DAYS)),
                ApprovalMethod.NO_APPROVAL_NEEDED,
                TaskPriority.MEDIUM,
                null,
                5L);
        ReflectionTestUtils.setField(task, "dueDate", dueDate);
        return task;
    }

    private Task activeTaskIn(GroupCategory category) {
        return taskIn(category, 1);
    }

    private Task deletedTaskIn(GroupCategory category) {
        Task task = taskIn(category, 1);
        task.setDeletedAt(new Date());
        return task;
    }

    private Task expiredTaskIn(GroupCategory category) {
        return taskIn(category, -1);
    }

    private Task expiredTaskPendingReviewIn(GroupCategory category) {
        Task task = expiredTaskIn(category);
        TaskSubmission submission = mock();
        when(submission.getStatus()).thenReturn(TaskSubmissionStatus.PENDING);
        List<TaskSubmission> submissions = task.getSubmissions();
        submissions.add(submission);
        return task;
    }

    private void givenTasksIn(GroupCategory category, Task... tasks) {
        when(taskRepository.findAllByGroupIdAndCategoryName(GROUP_ID, category.getName()))
                .thenReturn(List.of(tasks));
    }

    private boolean groupHasCategory(String name) {
        return group.getCategories().stream()
                .anyMatch(category -> category.getName().equals(name));
    }

    /* ====== DELETION PREVIEW ====== */

    @Test
    void previewCountsOnlyActiveAndPendingReviewTasks() throws Exception {
        givenTasksIn(
                cleaning,
                activeTaskIn(cleaning),
                expiredTaskPendingReviewIn(cleaning),
                expiredTaskIn(cleaning),
                deletedTaskIn(cleaning));

        var preview = deletionService.getDeletionPreview(GROUP_ID, CLEANING, ADMIN_ID);

        assertEquals(2, preview.openTasks());
    }

    @Test
    void previewOfCategoryWithoutTasksIsZero() throws Exception {
        givenTasksIn(cleaning);

        var preview = deletionService.getDeletionPreview(GROUP_ID, CLEANING, ADMIN_ID);

        assertEquals(0, preview.openTasks());
    }

    @Test
    void previewRequiresAdmin() {
        assertThrows(
                MissingPermissionsException.class,
                () -> deletionService.getDeletionPreview(GROUP_ID, CLEANING, MEMBER_ID));
    }

    /* ====== DELETION ====== */

    @Test
    void deleteCategoryWithoutTasksRemovesIt() throws Exception {
        givenTasksIn(cleaning);

        deletionService.deleteCategory(GROUP_ID, CLEANING, ADMIN_ID);

        assertFalse(groupHasCategory(CLEANING));
        assertFalse(groupHasCategory(UNCATEGORIZED));
    }

    @Test
    void deleteCategoryFindsItIgnoringCase() throws Exception {
        givenTasksIn(cleaning);

        deletionService.deleteCategory(GROUP_ID, "LIMPIEZA", ADMIN_ID);

        assertFalse(groupHasCategory(CLEANING));
    }

    @Test
    void deleteCategoryMovesAllItsTasksToUncategorized() throws Exception {
        Task active = activeTaskIn(cleaning);
        Task deleted = deletedTaskIn(cleaning);
        givenTasksIn(cleaning, active, deleted);

        deletionService.deleteCategory(GROUP_ID, CLEANING, ADMIN_ID);

        assertFalse(groupHasCategory(CLEANING));
        assertTrue(groupHasCategory(UNCATEGORIZED));
        assertEquals(UNCATEGORIZED, active.getGroupCategory().getName());
        assertEquals(UNCATEGORIZED, deleted.getGroupCategory().getName());
        verify(groupRepository).flush();
    }

    @Test
    void deleteCategoryReusesExistingUncategorized() throws Exception {
        GroupCategory existing = group.addCategory(UNCATEGORIZED);
        Task task = activeTaskIn(cleaning);
        givenTasksIn(cleaning, task);

        deletionService.deleteCategory(GROUP_ID, CLEANING, ADMIN_ID);

        assertSame(existing, task.getGroupCategory());
        assertEquals(
                1,
                group.getCategories().stream()
                        .filter(category -> category.getName().equals(UNCATEGORIZED))
                        .count());
    }

    @Test
    void deleteCategoryRequiresAdmin() {
        assertThrows(
                MissingPermissionsException.class, () -> deletionService.deleteCategory(GROUP_ID, CLEANING, MEMBER_ID));

        assertTrue(groupHasCategory(CLEANING));
    }

    @Test
    void deleteCategoryOfMissingGroupFails() {
        assertThrows(
                GroupNotFoundException.class,
                () -> deletionService.deleteCategory(MISSING_GROUP_ID, CLEANING, ADMIN_ID));
    }

    @Test
    void deleteMissingCategoryFails() {
        assertThrows(NoSuchEntityException.class, () -> deletionService.deleteCategory(GROUP_ID, "Compras", ADMIN_ID));
    }

    @Test
    void deleteCategoryUsedByComboRuleFails() {
        new ComboRule(group, "Combo limpieza", cleaning, BonusAction.SUM, 2.0, 2);
        Task task = activeTaskIn(cleaning);
        givenTasksIn(cleaning, task);

        assertThrows(ConflictException.class, () -> deletionService.deleteCategory(GROUP_ID, CLEANING, ADMIN_ID));

        assertTrue(groupHasCategory(CLEANING));
        assertSame(cleaning, task.getGroupCategory());
        verify(groupRepository, never()).flush();
    }

    @Test
    void deleteUncategorizedWithTasksFails() {
        GroupCategory uncategorized = group.addCategory(UNCATEGORIZED);
        givenTasksIn(uncategorized, activeTaskIn(uncategorized));

        assertThrows(ConflictException.class, () -> deletionService.deleteCategory(GROUP_ID, UNCATEGORIZED, ADMIN_ID));

        assertTrue(groupHasCategory(UNCATEGORIZED));
    }

    @Test
    void deleteEmptyUncategorizedRemovesIt() throws Exception {
        GroupCategory uncategorized = group.addCategory(UNCATEGORIZED);
        givenTasksIn(uncategorized);

        deletionService.deleteCategory(GROUP_ID, UNCATEGORIZED, ADMIN_ID);

        assertFalse(groupHasCategory(UNCATEGORIZED));
    }
}
