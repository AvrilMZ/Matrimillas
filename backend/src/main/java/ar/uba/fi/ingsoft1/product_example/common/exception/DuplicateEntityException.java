package ar.uba.fi.ingsoft1.product_example.common.exception;

import lombok.Getter;

public class DuplicateEntityException extends ConflictException {
    @Getter
    private final Object key;

    public DuplicateEntityException(Object key) {
        this(key, String.format("Entity with key %s already exists", key));
    }

    public DuplicateEntityException(Object key, String message) {
        super(message);
        this.key = key;
    }
}
