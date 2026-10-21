package ar.uba.fi.ingsoft1.product_example.model.transfer;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class SelfTransferException extends ConflictException {
    public SelfTransferException() {
        super("Cannot transfer points to oneself.");
    }
}
