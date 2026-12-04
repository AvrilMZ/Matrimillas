package ar.uba.fi.ingsoft1.product_example.model.group;

import lombok.experimental.FieldNameConstants;

@FieldNameConstants(onlyExplicitlyIncluded = true)
public enum GroupRole {
    @FieldNameConstants.Include
    ADMIN,

    @FieldNameConstants.Include
    REVIEWER,

    @FieldNameConstants.Include
    MEMBER;

    public String toStringWithPrefix() {
        return "ROLE_" + this;
    }

    public boolean canReview() {
        return this == ADMIN || this == REVIEWER;
    }

    public boolean canManageGroup() {
        return this == ADMIN;
    }
}
