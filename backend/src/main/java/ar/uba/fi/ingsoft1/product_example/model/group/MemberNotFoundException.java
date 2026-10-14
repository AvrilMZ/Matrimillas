package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class MemberNotFoundException extends NoSuchEntityException {
    public MemberNotFoundException(Long groupId, String username) {
        super(username, "El usuario" + username + " no es miembro del grupo" + groupId);
    }
}
