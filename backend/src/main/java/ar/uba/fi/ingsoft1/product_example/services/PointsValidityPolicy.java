package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Decides how long newly credited points remain valid. A group's own validity
 * ({@link Group#getPointsValidityDays()}) takes precedence; when it is {@code null},
 * the application's default ({@code app.points.validity}) applies.
 */
@Component
public class PointsValidityPolicy {

    private final Duration defaultValidity;

    public PointsValidityPolicy(@Value("${app.points.validity:PT720H}") Duration defaultValidity) {
        this.defaultValidity = defaultValidity;
    }

    public Duration validityFor(Group group) {
        Integer days = group.getPointsValidityDays();
        return days != null ? Duration.ofDays(days) : defaultValidity;
    }
}
