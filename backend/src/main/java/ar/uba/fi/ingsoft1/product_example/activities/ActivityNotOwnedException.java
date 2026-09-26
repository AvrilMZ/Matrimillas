package ar.uba.fi.ingsoft1.product_example.activities;

public class ActivityNotOwnedException extends RuntimeException {

    public ActivityNotOwnedException(Long activityId, Long userId) {
        super("El usuario " + userId + " no tiene permiso para eliminar la actividad " + activityId);
    }
}