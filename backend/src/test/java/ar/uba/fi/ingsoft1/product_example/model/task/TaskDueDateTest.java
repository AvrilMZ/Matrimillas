package ar.uba.fi.ingsoft1.product_example.model.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaskDueDateTest {
    private Group group;
    private GroupCategory category;
    private GroupMember creator;

    @BeforeEach
    void setUp() {
        var creatorUser = new User("user_1", "Creator", "creator@example.com", "password", UserRole.USER, null);
        group = new Group("group-01", creatorUser);
        creator = group.addMember(creatorUser, GroupRole.MEMBER);
        category = group.addCategory("Household");
    }

    @Test
    void storesAFutureDueDate() {
        Date dueDate = Date.from(Instant.now().plus(1, ChronoUnit.DAYS));

        Task task = newTask(dueDate);

        assertEquals(dueDate, task.getDueDate());
    }

    @Test
    void rejectsDueDateInThePast() {
        Date dueDate = Date.from(Instant.now().minus(1, ChronoUnit.DAYS));

        assertThrows(DueDateInvalidException.class, () -> newTask(dueDate));
    }

    private Task newTask(Date dueDate) {
        return new Task(
                group,
                category,
                creator,
                "Cook dinner",
                1,
                1,
                dueDate,
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                null,
                5L);
    }
}
