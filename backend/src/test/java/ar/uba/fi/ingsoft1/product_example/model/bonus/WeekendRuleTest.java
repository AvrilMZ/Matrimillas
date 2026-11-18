package ar.uba.fi.ingsoft1.product_example.model.bonus;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WeekendRuleTest {

    private WeekendRule rule;

    @BeforeEach
    void setup() {
        rule = new WeekendRule(mock(Group.class), "Weekend", BonusAction.PRODUCT, 2.0);
    }

    private TaskSubmission submissionAt(String instant) {
        TaskSubmission submission = mock();
        when(submission.getEffectiveCreatedAt()).thenReturn(Instant.parse(instant));
        return submission;
    }

    @Test
    void sundayNightInArgentinaMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-11-09T02:30:00Z")));
    }

    @Test
    void mondayAfterMidnightInArgentinaDoesNotMeetCondition() {
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-11-09T03:30:00Z")));
    }

    @Test
    void previewUsesArgentineWeekend() {
        assertTrue(rule.wouldApplyTo(mock(GroupMember.class), mock(Task.class), Instant.parse("2026-11-09T02:30:00Z")));
    }
}
