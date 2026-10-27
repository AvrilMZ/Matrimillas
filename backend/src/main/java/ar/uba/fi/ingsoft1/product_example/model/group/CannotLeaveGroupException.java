package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class CannotLeaveGroupException extends ConflictException {
    public CannotLeaveGroupException(String message) {
        super(message);
    }
}
