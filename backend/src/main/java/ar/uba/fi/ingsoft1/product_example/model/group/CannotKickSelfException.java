package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class CannotKickSelfException extends ConflictException {
    public CannotKickSelfException() {
        super("You cannot kick yourself from the group. Use leave instead if you want to exit.");
    }
}
