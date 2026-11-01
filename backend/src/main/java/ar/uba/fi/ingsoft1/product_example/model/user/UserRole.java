package ar.uba.fi.ingsoft1.product_example.model.user;

import lombok.experimental.FieldNameConstants;

@FieldNameConstants(onlyExplicitlyIncluded = true)
public enum UserRole {
    @FieldNameConstants.Include
    SUPERADMIN,
    @FieldNameConstants.Include
    USER;

    public String toStringWithPrefix() {
        return "ROLE_" + this;
    }
}
