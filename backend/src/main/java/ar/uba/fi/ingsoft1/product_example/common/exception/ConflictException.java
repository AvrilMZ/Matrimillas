package ar.uba.fi.ingsoft1.product_example.common.exception;

public class ConflictException extends Exception {
    public ConflictException(Object key) {
        this(String.format("Conflict for key %s", key));
    }

    public ConflictException(Object key, String message) {
        super(message);
    }

    public ConflictException(String message) {
        super(message);
    }

    public ConflictException() {
        super();
    }
}
