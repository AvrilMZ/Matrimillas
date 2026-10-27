package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;

public interface GroupMemberSettlementService {

    double calculateCurrentPoints(GroupMember member);

    void settle(GroupMember member, double points, GroupExitReason reason);
}
