package ar.uba.fi.ingsoft1.product_example.model.bonus;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-155: Combo bonus rules and their weekly window.
 */
class ComboRuleTest {

    /** Sunday 2026-05-17 in Argentina, inside the week that starts on Monday 2026-05-11. */
    private static final Instant MOMENT = Instant.parse("2026-05-17T15:00:00Z");

    private GroupMember member;
    private GroupCategory category;
    private GroupCategory otherCategory;
    private Task task;
    private ComboRule rule;
    private final List<TaskSubmission> submissions = new ArrayList<>();

    @BeforeEach
    void setup() {
        Group group = mock(Group.class);
        category = mock(GroupCategory.class);
        otherCategory = mock(GroupCategory.class);
        when(category.getGroup()).thenReturn(group);
        when(category.getName()).thenReturn("Chores");
        when(otherCategory.getGroup()).thenReturn(group);
        when(otherCategory.getName()).thenReturn("Other");

        task = mock(Task.class);
        when(task.getGroupCategory()).thenReturn(category);
        when(task.getApprovalMethod()).thenReturn(ApprovalMethod.NO_APPROVAL_NEEDED);

        member = mock(GroupMember.class);
        when(member.getSubmissions()).thenReturn(submissions);

        rule = new ComboRule(group, "Weekly combo", category, BonusAction.SUM, 5.0, 3);
    }

    private TaskSubmission mockSubmission(String instant, TaskSubmissionStatus status) {
        return mockSubmission(Instant.parse(instant), status, task);
    }

    private TaskSubmission mockSubmission(Instant moment, TaskSubmissionStatus status) {
        return mockSubmission(moment, status, task);
    }

    private TaskSubmission mockSubmission(Instant moment, TaskSubmissionStatus status, Task owner) {
        TaskSubmission submission = mock(TaskSubmission.class);
        when(submission.getSubmitter()).thenReturn(member);
        when(submission.getTask()).thenReturn(owner);
        when(submission.getEffectiveCreatedAt()).thenReturn(moment);
        when(submission.getStatus()).thenReturn(status);
        return submission;
    }

    private TaskSubmission approved(String instant) {
        return mockSubmission(instant, TaskSubmissionStatus.APPROVED);
    }

    private TaskSubmission realSubmission(String instant) {
        TaskSubmission submission = new TaskSubmission(task, member, null, "Done");
        ReflectionTestUtils.setField(submission, "createdAt", Instant.parse(instant));
        return submission;
    }

    private TaskSubmission rejectedRealSubmission(String instant) {
        TaskSubmission submission = realSubmission(instant);
        submission.addReview(
                new TaskReview(submission, mock(GroupMember.class), TaskReviewResult.REJECTED, "Not clean"));
        return submission;
    }

    /* ====== GENERAL MATCHING ====== */

    @Test
    void appliesOnlyToTasksOfItsCategory() {
        assertTrue(rule.appliesToTask(task));

        Task otherTask = mock(Task.class);
        when(otherTask.getGroupCategory()).thenReturn(otherCategory);
        assertFalse(rule.appliesToTask(otherTask));
    }

    @Test
    void meetsConditionWhenRequiredTasksAreApprovedInTheWeek() {
        TaskSubmission last = approved("2026-05-16T15:00:00Z");
        submissions.addAll(List.of(approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z"), last));

        assertTrue(rule.meetsConditionForBonus(last));
    }

    @Test
    void doesNotMeetConditionBeforeAllRequiredTasksAreApproved() {
        submissions.addAll(List.of(
                approved("2026-05-12T15:00:00Z"),
                approved("2026-05-14T15:00:00Z"),
                mockSubmission("2026-05-16T15:00:00Z", TaskSubmissionStatus.PENDING)));

        assertFalse(rule.meetsConditionForBonus(approved("2026-05-16T15:00:00Z")));
    }

    @Test
    void doesNotCountPendingOrRejectedSubmissions() {
        submissions.addAll(List.of(
                approved("2026-05-12T15:00:00Z"),
                mockSubmission("2026-05-14T15:00:00Z", TaskSubmissionStatus.PENDING),
                mockSubmission("2026-05-16T15:00:00Z", TaskSubmissionStatus.REJECTED)));

        assertFalse(rule.meetsConditionForBonus(approved("2026-05-17T15:00:00Z")));
    }

    @Test
    void doesNotCreditTheComboMoreThanOncePerWeek() {
        submissions.addAll(List.of(
                approved("2026-05-11T15:00:00Z"),
                approved("2026-05-13T15:00:00Z"),
                approved("2026-05-15T15:00:00Z"),
                approved("2026-05-16T15:00:00Z")));

        // The combo is credited exactly when the count reaches the required amount.
        assertFalse(rule.meetsConditionForBonus(approved("2026-05-17T15:00:00Z")));
    }

    @Test
    void ignoresApprovedSubmissionsFromOtherCategories() {
        Task otherTask = mock(Task.class);
        when(otherTask.getGroupCategory()).thenReturn(otherCategory);
        submissions.addAll(List.of(
                approved("2026-05-12T15:00:00Z"),
                approved("2026-05-14T15:00:00Z"),
                mockSubmission(Instant.parse("2026-05-16T15:00:00Z"), TaskSubmissionStatus.APPROVED, otherTask)));

        assertFalse(rule.meetsConditionForBonus(approved("2026-05-17T15:00:00Z")));
    }

    /* ====== WEEKLY WINDOW ====== */

    @Test
    void countsOnlySubmissionsOfTheCurrentArgentineWeek() {
        submissions.addAll(List.of(
                approved("2026-05-10T15:00:00Z"), // previous week
                approved("2026-05-12T15:00:00Z"),
                approved("2026-05-16T15:00:00Z")));

        assertFalse(rule.meetsConditionForBonus(mockSubmission(MOMENT, TaskSubmissionStatus.APPROVED)));
    }

    @Test
    void weekStartsAtMondayMidnightInArgentina() {
        submissions.addAll(List.of(
                approved("2026-05-11T02:59:00Z"), // Sunday 23:59 in Argentina
                approved("2026-05-12T15:00:00Z"),
                approved("2026-05-16T15:00:00Z")));

        assertFalse(rule.meetsConditionForBonus(mockSubmission(MOMENT, TaskSubmissionStatus.APPROVED)));

        submissions.set(0, approved("2026-05-11T03:00:00Z")); // Monday 00:00 in Argentina

        assertTrue(rule.meetsConditionForBonus(mockSubmission(MOMENT, TaskSubmissionStatus.APPROVED)));
    }

    @Test
    void requiresAFullComboInTheNewWeekEvenIfThePreviousWeekWasCompleted() {
        submissions.addAll(List.of(
                approved("2026-05-04T15:00:00Z"), approved("2026-05-06T15:00:00Z"), approved("2026-05-08T15:00:00Z")));

        assertFalse(rule.meetsConditionForBonus(mockSubmission(MOMENT, TaskSubmissionStatus.APPROVED)));

        submissions.clear();
        submissions.addAll(List.of(
                approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z"), approved("2026-05-16T15:00:00Z")));

        assertTrue(rule.meetsConditionForBonus(mockSubmission(MOMENT, TaskSubmissionStatus.APPROVED)));
    }

    /* ====== APPEALS ====== */

    @Test
    void appealDoesNotMoveTheOriginalSubmissionIntoAnotherWeek() {
        TaskSubmission original = rejectedRealSubmission("2026-05-06T15:00:00Z"); // previous week
        TaskSubmission appeal = new TaskSubmission(original, "Please review");
        ReflectionTestUtils.setField(appeal, "createdAt", Instant.parse("2026-05-13T15:00:00Z")); // current week
        submissions.addAll(
                List.of(original, appeal, approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z")));

        // The appeal is approved and counted in the week of the original submission.
        assertFalse(rule.meetsConditionForBonus(appeal));
    }

    @Test
    void appealStillCountsInTheWeekOfTheOriginalSubmission() {
        TaskSubmission original = rejectedRealSubmission("2026-05-13T15:00:00Z"); // current week
        TaskSubmission appeal = new TaskSubmission(original, "Please review");
        ReflectionTestUtils.setField(appeal, "createdAt", Instant.parse("2026-05-27T15:00:00Z")); // later week
        submissions.addAll(
                List.of(original, appeal, approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z")));

        assertTrue(rule.meetsConditionForBonus(appeal));
    }

    /* ====== PREVIEW ====== */

    @Test
    void previewCountsTheSubmissionThatWouldBeCreatedNow() {
        submissions.addAll(List.of(approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z")));

        assertTrue(rule.wouldApplyTo(member, task, MOMENT));
    }

    @Test
    void previewDoesNotDoubleCountWhenTheComboIsAlreadyComplete() {
        submissions.addAll(List.of(
                approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z"), approved("2026-05-16T15:00:00Z")));

        assertFalse(rule.wouldApplyTo(member, task, MOMENT));
    }

    @Test
    void previewUsesTheWeekOfTheGivenMoment() {
        submissions.addAll(List.of(approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z")));

        assertTrue(rule.wouldApplyTo(member, task, MOMENT));
        assertFalse(rule.wouldApplyTo(member, task, MOMENT.plusSeconds(7 * 24 * 60 * 60)));
    }

    @Test
    void previewDoesNotApplyToTasksOfAnotherCategory() {
        Task otherTask = mock(Task.class);
        when(otherTask.getGroupCategory()).thenReturn(otherCategory);
        submissions.addAll(List.of(approved("2026-05-12T15:00:00Z"), approved("2026-05-14T15:00:00Z")));

        assertFalse(rule.wouldApplyTo(member, otherTask, MOMENT));
    }
}
