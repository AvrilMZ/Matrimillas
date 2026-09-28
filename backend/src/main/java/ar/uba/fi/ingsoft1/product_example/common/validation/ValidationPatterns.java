package ar.uba.fi.ingsoft1.product_example.common.validation;

public final class ValidationPatterns {
    private ValidationPatterns() {}

    public static final String ALPHANUMERIC = "^[a-zA-Z0-9 ]+$";
    public static final String PASSWORD = "^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[*$_]).+$";
}
