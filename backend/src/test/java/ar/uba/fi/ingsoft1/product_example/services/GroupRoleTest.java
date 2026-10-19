package ar.uba.fi.ingsoft1.product_example.model.group;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroupRoleTest {

    @Test
    void adminAndReviewerCanReview() {
        assertTrue(GroupRole.ADMIN.canReview());
        assertTrue(GroupRole.REVIEWER.canReview());
        assertFalse(GroupRole.MEMBER.canReview());
    }

    @Test
    void onlyAdminCanManageGroup() {
        assertTrue(GroupRole.ADMIN.canManageGroup());
        assertFalse(GroupRole.REVIEWER.canManageGroup());
        assertFalse(GroupRole.MEMBER.canManageGroup());
    }
}
