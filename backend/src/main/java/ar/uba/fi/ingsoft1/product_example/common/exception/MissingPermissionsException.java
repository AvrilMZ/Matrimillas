package ar.uba.fi.ingsoft1.product_example.common.exception;

public class MissingPermissionsException extends Exception {
    public MissingPermissionsException(String message) {
        super(message);
    }

    public MissingPermissionsException() {
        super();
    }
}
