package ar.uba.fi.ingsoft1.product_example.config.security;

class JwtTokenException extends RuntimeException {
    JwtTokenException(String message) {
        super(message);
    }

    JwtTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
