package ar.uba.fi.ingsoft1.product_example.activities;

public class ActivityNotFoundException extends RuntimeException {
    public ActivityNotFoundException(Long activityId) {
        super("Activity not found with id: " + activityId);
    }
}
