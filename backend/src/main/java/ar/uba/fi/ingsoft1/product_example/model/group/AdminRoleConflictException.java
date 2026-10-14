package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class AdminRoleConflictException extends ConflictException {
    public AdminRoleConflictException(String message) {
        super(message);
    }
}
