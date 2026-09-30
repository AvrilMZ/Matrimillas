package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.UnauthorizedException;

public class ActivityNotOwnedException extends UnauthorizedException {

    public ActivityNotOwnedException(Long activityId, String username) {
        super("El usuario " + username + " no tiene permiso para eliminar la actividad " + activityId);
    }
}
