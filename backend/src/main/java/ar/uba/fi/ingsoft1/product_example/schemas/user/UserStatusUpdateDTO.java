package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusUpdateDTO(@NotNull Status status) {
    public enum Status {
        ACTIVE,
        SUSPENDED
    }

    public UserStatus userStatus() {
        return status == Status.ACTIVE ? UserStatus.ACTIVE : UserStatus.SUSPENDED;
    }
}
