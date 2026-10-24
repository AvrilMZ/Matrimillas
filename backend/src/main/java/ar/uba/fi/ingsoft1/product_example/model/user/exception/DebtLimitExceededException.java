package ar.uba.fi.ingsoft1.product_example.model.user.exception;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class DebtLimitExceededException extends ConflictException {
    public DebtLimitExceededException(double pointsToRecover) {
        super("This operation exceeds the group's debt limit by " + pointsToRecover + " points.");
    }
}
