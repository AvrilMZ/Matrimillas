package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;

public class InsufficientGroupPermissionsException extends MissingPermissionsException {
    public InsufficientGroupPermissionsException(String message) {
        super(message);
    }
}
