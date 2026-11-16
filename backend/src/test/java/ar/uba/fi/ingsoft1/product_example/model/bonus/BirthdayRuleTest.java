package ar.uba.fi.ingsoft1.product_example.model.bonus;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit Tests
 * SCRUM-126: Birth date in user profile
 */
class BirthdayRuleTest {

    private BirthdayRule rule;
    private GroupMember member;
    private Task task;

    @BeforeEach
    void setup() {
        rule = new BirthdayRule(mock(Group.class), "Cumple", BonusAction.PRODUCT, 2.0);
        User user = new User("user_1", "User", "user@test.com", "password", UserRole.USER, LocalDate.of(2000, 5, 17));
        member = mock();
        when(member.getUser()).thenReturn(user);
        task = mock();
    }

    private TaskSubmission submissionAt(String instant) {
        TaskSubmission submission = mock();
        when(submission.getSubmitter()).thenReturn(member);
        when(submission.getEffectiveCreatedAt()).thenReturn(Instant.parse(instant));
        return submission;
    }

    @Test
    void submissionOnBirthdayMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-17T15:00:00Z")));
    }

    @Test
    void submissionOnAnotherDayDoesNotMeetCondition() {
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-06-01T15:00:00Z")));
    }

    @Test
    void submissionBeforeMidnightInArgentinaMeetsCondition() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-18T02:59:00Z")));
    }

    @Test
    void midnightAfterBirthdayInArgentinaDoesNotMeetCondition() {
        assertFalse(rule.meetsConditionForBonus(submissionAt("2026-05-18T03:00:00Z")));
    }

    @Test
    void usesArgentineDateInsteadOfUtcDate() {
        assertTrue(rule.meetsConditionForBonus(submissionAt("2026-05-18T02:00:00Z")));
    }

    @Test
    void wouldApplyToMemberOnBirthday() {
        assertTrue(rule.wouldApplyTo(member, task, Instant.parse("2026-05-17T15:00:00Z")));
    }

    @Test
    void wouldNotApplyToMemberOnAnotherDay() {
        assertFalse(rule.wouldApplyTo(member, task, Instant.parse("2026-05-20T15:00:00Z")));
    }

    @Test
    void appliesToAnyTask() {
        assertTrue(rule.appliesToTask(task));
    }
}
