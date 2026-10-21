package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.transfer.SelfTransferException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferDTO;
import java.util.List;

public interface TransferService {

    TransferDTO transfer(long groupId, String fromUsername, TransferCreateDTO data)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException, UserNotFoundException,
                    SelfTransferException, DebtLimitExceededException;

    List<TransferDTO> getTransfers(long groupId, String requesterUsername)
            throws GroupNotFoundException, MissingPermissionsException, UserNotFoundException;
}
