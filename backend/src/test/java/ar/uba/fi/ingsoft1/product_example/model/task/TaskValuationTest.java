package ar.uba.fi.ingsoft1.product_example.model.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaskValuationTest {
    private static final long INITIAL_VALUATION = 10L;

    private Group group;
    private GroupMember creator;
    private GroupMember member;
    private Task task;

    @BeforeEach
    void setUp() {
        var creatorUser = new User("user_1", "Creator", "creator@example.com", "password", UserRole.USER, null);
        var memberUser = new User("user_2", "Member", "member@example.com", "password", UserRole.USER, null);

        group = new Group("group-01", creatorUser);
        creator = group.addMember(creatorUser, GroupRole.MEMBER);
        member = group.addMember(memberUser, GroupRole.MEMBER);
        var category = group.addCategory("Household");

        task = new Task(
                group,
                category,
                creator,
                "Cook dinner",
                1,
                1,
                new Date(System.currentTimeMillis() + 86_400_000),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                INITIAL_VALUATION);
    }

    @Test
    void taskIsValuedByItsCreatorWhenCreated() {
        assertEquals(1, task.getValuations().size());
        assertEquals((double) INITIAL_VALUATION, task.getValuation());
    }

    @Test
    void addsValuationForMembersThatDidNotValueYet() {
        task.setValuation(member, 20L);

        assertEquals(2, task.getValuations().size());
        // The valuation doesnt update until the next close
        assertEquals(INITIAL_VALUATION, task.getValuation());
    }

    @Test
    void replacesTheValuationOfAMemberThatAlreadyValued() {
        task.setValuation(creator, 42L);

        assertEquals(1, task.getValuations().size());
        assertEquals(INITIAL_VALUATION, task.getValuation());
    }

    @Test
    void rejectsValuationsComingFromMembersOfOtherGroups() {
        var otherGroup = new Group("group-02", creator.getUser());
        var outsider = otherGroup.addMember(creator.getUser(), GroupRole.MEMBER);

        assertThrows(IllegalArgumentException.class, () -> task.setValuation(outsider, 5L));
        assertEquals(1, task.getValuations().size());
    }
}
