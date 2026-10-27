package ar.uba.fi.ingsoft1.product_example.model.user.exception;

public class PasswordReuseException extends Exception {
    public PasswordReuseException() {
        super("New password must be different from the current password");
    }
}
