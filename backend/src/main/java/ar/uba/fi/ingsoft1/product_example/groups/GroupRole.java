package ar.uba.fi.ingsoft1.product_example.groups;

import lombok.experimental.FieldNameConstants;

@FieldNameConstants(onlyExplicitlyIncluded = true)
public enum GroupRole {

    @FieldNameConstants.Include
    ADMIN,

    @FieldNameConstants.Include
    MEMBER;

    public String toStringWithPrefix() {
        return "ROLE_" + this;
    }
}