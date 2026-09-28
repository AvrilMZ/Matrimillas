package ar.uba.fi.ingsoft1.product_example.model.activity;

public class ActivityNotOwnedException extends RuntimeException {

    public ActivityNotOwnedException(Long activityId, String username) {
        super("El usuario " + username + " no tiene permiso para eliminar la actividad " + activityId);
    }
}
