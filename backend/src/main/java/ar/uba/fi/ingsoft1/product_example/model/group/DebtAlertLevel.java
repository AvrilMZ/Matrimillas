package ar.uba.fi.ingsoft1.product_example.model.group;

public enum DebtAlertLevel {
    NONE(0),
    WARNING(1),
    LIMIT_REACHED(2);

    private final int severity;

    DebtAlertLevel(int severity) {
        this.severity = severity;
    }

    public static DebtAlertLevel from(double balance, int debtLimit, double warningRatio) {
        if (debtLimit <= 0 || balance >= 0) {
            return NONE;
        }

        double debt = -balance;
        if (debt >= debtLimit) {
            return LIMIT_REACHED;
        }
        if (debt >= debtLimit * warningRatio) {
            return WARNING;
        }
        return NONE;
    }

    public boolean isMoreSevereThan(DebtAlertLevel other) {
        return severity > other.severity;
    }

    public boolean isLessSevereThan(DebtAlertLevel other) {
        return severity < other.severity;
    }
}
