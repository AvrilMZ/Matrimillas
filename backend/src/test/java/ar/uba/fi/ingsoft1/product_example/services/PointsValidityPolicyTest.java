package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class PointsValidityPolicyTest {

    private static final Duration DEFAULT_VALIDITY = Duration.ofHours(720);

    private final PointsValidityPolicy policy = new PointsValidityPolicy(DEFAULT_VALIDITY);

    private Group newGroup() {
        User creator = new User("ana", "Ana", "ana@test.com", "password", UserRole.USER, null);
        return new Group("Family", creator);
    }

    @Test
    void returnsTheGroupDaysWhenConfigured() {
        Group group = newGroup();
        group.changePointsValidity(10);

        assertEquals(Duration.ofDays(10), policy.validityFor(group));
    }

    @Test
    void returnsTheDefaultValidityWhenTheGroupHasNone() {
        Group group = newGroup();

        assertEquals(DEFAULT_VALIDITY, policy.validityFor(group));
    }
}
