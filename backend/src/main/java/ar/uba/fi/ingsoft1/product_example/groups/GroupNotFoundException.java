package ar.uba.fi.ingsoft1.product_example.groups;

public class GroupNotFoundException extends RuntimeException {
    public GroupNotFoundException(Long groupId) {
        super("No se encontró el grupo con ID: " + groupId);
    }
}
