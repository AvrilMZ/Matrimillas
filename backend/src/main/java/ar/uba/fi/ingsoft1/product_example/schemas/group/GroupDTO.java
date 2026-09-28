package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;

public record GroupDTO(long id, String name) {
    public GroupDTO(Group group) {
        this(group.getId(), group.getName());
    }
}
