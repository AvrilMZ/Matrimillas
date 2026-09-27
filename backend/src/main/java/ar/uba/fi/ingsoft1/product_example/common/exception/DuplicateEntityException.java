package ar.uba.fi.ingsoft1.product_example.common.exception;

public class DuplicateEntityException extends Exception {
    public DuplicateEntityException(Object entityId) {
        super(String.format("Entity with id %s already exists", entityId));
    }
}
