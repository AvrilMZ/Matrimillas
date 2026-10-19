package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class TaskNotFoundException extends NoSuchEntityException {
    public TaskNotFoundException(String message) {
        super(message);
    }
}
