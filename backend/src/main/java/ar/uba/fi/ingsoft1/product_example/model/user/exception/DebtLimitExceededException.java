package ar.uba.fi.ingsoft1.product_example.model.user.exception;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class DebtLimitExceededException extends ConflictException {
    public DebtLimitExceededException(int pointsToRecover) {
        super("La operación supera el límite de deuda. Necesitás recuperar " + pointsToRecover + " puntos.");
    }
}
