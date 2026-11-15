package ar.uba.fi.ingsoft1.product_example.model.bonus;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.time.Instant;
import java.time.MonthDay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DateRuleTest {

    private DateRule rule;

    @BeforeEach
    void setup() {
        rule = new DateRule(mock(Group.class), "May", BonusAction.SUM, 2.0, MonthDay.of(5, 1), MonthDay.of(5, 31));
    }

    private TaskSubmission submissionAt(String instant) {
        TaskSubmission submission = mock();
        when(submission.getEffectiveCreatedAt()).thenReturn(Instant.parse(instant));
        return submission;
    }

    @Test
    void submissionInsideRangeMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-17T15:00:00Z")));
    }

    @Test
    void submissionOnRangeStartMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-01T15:00:00Z")));
    }

    @Test
    void submissionOnRangeEndMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-31T15:00:00Z")));
    }

    @Test
    void submissionOutsideRangeDoesNotMeetCondition() {
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-06-01T15:00:00Z")));
    }

    @Test
    void usesArgentineDateAtRangeStart() {
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-05-01T02:59:00Z")));
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-01T03:00:00Z")));
    }

    @Test
    void usesArgentineDateAtRangeEnd() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-06-01T02:59:00Z")));
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-06-01T03:00:00Z")));
    }

    @Test
    void previewUsesTheGivenMoment() {
        GroupMember member = mock(GroupMember.class);
        Task task = mock(Task.class);

        assertTrue(rule.wouldApplyTo(member, task, Instant.parse("2026-05-17T15:00:00Z")));
        assertFalse(rule.wouldApplyTo(member, task, Instant.parse("2026-06-17T15:00:00Z")));
    }

    @Test
    void appliesToAnyTask() {
        assertTrue(rule.appliesToTask(mock(Task.class)));
    }
}
