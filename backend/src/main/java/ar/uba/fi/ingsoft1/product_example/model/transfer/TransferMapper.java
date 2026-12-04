package ar.uba.fi.ingsoft1.product_example.model.transfer;

import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferDTO;

public class TransferMapper {

    public static TransferDTO toTransferDTO(PointTransfer transfer) {
        return new TransferDTO(
                transfer.getId(),
                transfer.getGroup().getId(),
                transfer.getFromUsername(),
                transfer.getToUsername(),
                transfer.getAmount(),
                transfer.getCreatedAt());
    }
}
