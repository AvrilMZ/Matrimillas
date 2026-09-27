package ar.uba.fi.ingsoft1.product_example.groups;

public record GroupDTO(long id, String name) {
    public GroupDTO(Group group) {
        this(group.getId(), group.getName());
    }
}
