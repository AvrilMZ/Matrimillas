package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;

public interface GroupMemberSettlementService {

    void settle(GroupMember member, GroupExitReason reason);
}
