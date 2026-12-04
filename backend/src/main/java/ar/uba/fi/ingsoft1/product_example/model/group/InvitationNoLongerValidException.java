package ar.uba.fi.ingsoft1.product_example.model.group;

public class InvitationNoLongerValidException extends Exception {
    public InvitationNoLongerValidException() {
        super("The invitation has expired or has already been accepted");
    }
}
