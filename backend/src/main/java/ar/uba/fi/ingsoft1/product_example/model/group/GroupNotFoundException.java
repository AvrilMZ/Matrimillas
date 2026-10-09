package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class GroupNotFoundException extends NoSuchEntityException {
    public GroupNotFoundException(Long groupId) {
        super(groupId, "No se encontró el grupo con ID: " + groupId);
    }
}
