package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotLeaveGroupException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupLeavePreviewDTO;

public interface GroupLeaveService {

    void leaveGroup(long groupId, Long userId, String newOwnerUsername)
            throws GroupNotFoundException, MissingPermissionsException, CannotLeaveGroupException,
                    MemberNotFoundException, ConflictException;

    GroupLeavePreviewDTO getLeavePreview(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException;
}
