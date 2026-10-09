package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class ActivityNotDeletableException extends ConflictException {
    public ActivityNotDeletableException(Long activityId) {
        super("La actividad " + activityId + " ya fue completada y no puede eliminarse");
    }
}
