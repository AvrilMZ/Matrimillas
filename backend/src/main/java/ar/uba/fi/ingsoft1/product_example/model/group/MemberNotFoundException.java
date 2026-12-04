package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class MemberNotFoundException extends NoSuchEntityException {
    public MemberNotFoundException(Long groupId, String username) {
        super(username, "The user " + username + " is not a member of group " + groupId);
    }
}
