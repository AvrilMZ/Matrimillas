package ar.uba.fi.ingsoft1.product_example.model.user.exception;

import ar.uba.fi.ingsoft1.product_example.common.exception.UnauthorizedException;

public class InvalidPasswordException extends UnauthorizedException {
    public InvalidPasswordException() {
        super();
    }

    public InvalidPasswordException(String message) {
        super(message);
    }
}
