package ar.uba.fi.ingsoft1.product_example.model.user.exception;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class UserNotFoundException extends NoSuchEntityException {
    public UserNotFoundException(Object entityId) {
        super(entityId);
    }
}
