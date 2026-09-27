package ar.uba.fi.ingsoft1.product_example.common.exception;

public class NoSuchEntityException extends Exception {
    public NoSuchEntityException(Object entityId) {
        super(String.format("Entity %s does not exist", entityId));
    }
}
