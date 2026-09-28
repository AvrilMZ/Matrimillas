package ar.uba.fi.ingsoft1.product_example.model.activity;

public class ActivityNotDeletableException extends RuntimeException {
    public ActivityNotDeletableException(Long activityId) {
        super("La actividad " + activityId + " ya fue completada y no puede eliminarse");
    }
}
