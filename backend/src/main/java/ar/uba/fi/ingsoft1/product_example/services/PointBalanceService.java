package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;

public interface PointBalanceService {

    PointBalanceDTO getBalance(long groupId, Long userId) throws GroupNotFoundException, MissingPermissionsException;

    PointBalanceDTO getBalance(GroupMember member);
}
