package ar.uba.fi.ingsoft1.product_example.common.exception;

import lombok.Getter;

public class NoSuchEntityException extends Exception {
    @Getter
    private final Object key;

    public NoSuchEntityException(Object key) {
        this(key, String.format("Entity with key %s does not exist", key));
    }

    public NoSuchEntityException(Object key, String message) {
        super(message);
        this.key = key;
    }
}
