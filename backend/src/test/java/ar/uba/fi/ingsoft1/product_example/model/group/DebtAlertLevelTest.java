package ar.uba.fi.ingsoft1.product_example.model.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DebtAlertLevelTest {

    private static final int DEBT_LIMIT = 50;
    private static final double WARNING_RATIO = 0.8;

    @Test
    void positiveBalanceHasNoAlert() {
        assertEquals(DebtAlertLevel.NONE, DebtAlertLevel.from(10, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void zeroOrNegativeLimitHasNoAlert() {
        assertEquals(DebtAlertLevel.NONE, DebtAlertLevel.from(-1, 0, WARNING_RATIO));
        assertEquals(DebtAlertLevel.NONE, DebtAlertLevel.from(-1, -5, WARNING_RATIO));
    }

    @Test
    void debtBelowWarningRatioHasNoAlert() {
        assertEquals(DebtAlertLevel.NONE, DebtAlertLevel.from(-39, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void debtExactlyAtWarningRatioIsWarning() {
        assertEquals(DebtAlertLevel.WARNING, DebtAlertLevel.from(-40, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void debtJustBelowTheLimitIsStillWarning() {
        assertEquals(DebtAlertLevel.WARNING, DebtAlertLevel.from(-49.99, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void debtExactlyAtTheLimitIsLimitReached() {
        assertEquals(DebtAlertLevel.LIMIT_REACHED, DebtAlertLevel.from(-50, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void debtAboveTheLimitIsAlsoLimitReached() {
        assertEquals(DebtAlertLevel.LIMIT_REACHED, DebtAlertLevel.from(-51, DEBT_LIMIT, WARNING_RATIO));
    }

    @Test
    void levelsAreOrderedBySeverity() {
        assertTrue(DebtAlertLevel.LIMIT_REACHED.isMoreSevereThan(DebtAlertLevel.WARNING));
        assertTrue(DebtAlertLevel.WARNING.isMoreSevereThan(DebtAlertLevel.NONE));
        assertTrue(DebtAlertLevel.WARNING.isLessSevereThan(DebtAlertLevel.LIMIT_REACHED));
        assertFalse(DebtAlertLevel.NONE.isMoreSevereThan(DebtAlertLevel.NONE));
    }
}
