package ar.uba.fi.ingsoft1.product_example.model.task;

public class DueDateInvalidException extends RuntimeException {
    public DueDateInvalidException(String message) {
        super(message);
    }
}
