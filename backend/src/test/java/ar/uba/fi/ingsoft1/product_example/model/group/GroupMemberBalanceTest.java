package ar.uba.fi.ingsoft1.product_example.model.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit Tests
 * SCRUM-42: Negative balance limit
 *
 * Balance rules for a membership, tested without Spring or mocks.
 */
class GroupMemberBalanceTest {

    private static final int DEBT_LIMIT = 50;

    private GroupMember member;

    @BeforeEach
    void setup() {
        User user = new User("member", "Member", "member@test.com", "password", UserRole.USER, null);
        member = new GroupMember(new Group("Group", user), user, GroupRole.MEMBER);
    }

    /**
     * Test: A new membership starts with a balance of 0.
     */
    @Test
    void newMemberStartsWithZeroBalance() {
        assertEquals(0, member.getBalance());
    }

    /**
     * S-42 | "If the transaction keeps the resulting balance within the allowed limit,
     * the system processes it successfully"
     *
     * Test: With a balance of 0, debiting 30 with a limit of 50 leaves the balance at -30.
     */
    @Test
    void debitWithinDebtLimitLeavesNegativeBalance() throws Exception {
        member.debit(30, DEBT_LIMIT);

        assertEquals(-30, member.getBalance());
    }

    /**
     * S-42 | Edge case: reaching exactly the debt limit is allowed.
     */
    @Test
    void debitReachingExactlyTheDebtLimitIsAllowed() throws Exception {
        member.debit(50, DEBT_LIMIT);

        assertEquals(-50, member.getBalance());
    }

    /**
     * S-42 | "If the transaction would exceed the negative balance limit,
     * the system rejects it"
     *
     * Test: Debiting beyond the limit throws an exception and the balance is unchanged.
     */
    @Test
    void debitBeyondDebtLimitIsRejectedAndBalanceUnchanged() {
        assertThrows(DebtLimitExceededException.class, () -> member.debit(60, DEBT_LIMIT));

        assertEquals(0, member.getBalance());
    }

    /**
     * S-42 | "...and shows a message stating how many points the user must recover"
     *
     * Test: With a balance of 0 and a limit of 50, debiting 60 reports 10 points to recover.
     */
    @Test
    void rejectionMessageIncludesPointsToRecover() {
        var exception = assertThrows(DebtLimitExceededException.class, () -> member.debit(60, DEBT_LIMIT));

        assertTrue(exception.getMessage().contains("10"));
    }

    /**
     * S-42 | "If the user has reached the limit and receives points, the system credits them
     * and progressively restores their spending capacity"
     *
     * Test: A member at the limit cannot debit; after receiving 20 points, they can debit 20.
     */
    @Test
    void creditAfterReachingLimitRestoresSpendingCapacity() throws Exception {
        member.debit(50, DEBT_LIMIT);
        assertThrows(DebtLimitExceededException.class, () -> member.debit(1, DEBT_LIMIT));

        member.credit(20);
        assertEquals(-30, member.getBalance());

        member.debit(20, DEBT_LIMIT);
        assertEquals(-50, member.getBalance());
    }
}
