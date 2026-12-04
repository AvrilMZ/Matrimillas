package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotKickSelfException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;

public interface GroupKickService {

    void kickMember(long groupId, Long actorUserId, String targetUsername)
            throws GroupNotFoundException, MissingPermissionsException, CannotKickSelfException,
                    MemberNotFoundException, ConflictException;
}
