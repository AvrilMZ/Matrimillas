package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupMemberDTO;

public class GroupMapper {

    public static GroupDTO toGroupDTO(Group group) {
        return new GroupDTO(group.getId(), group.getName(), group.getDebtLimit(), group.getPointsValidityDays());
    }

    public static GroupMemberDTO toGroupMemberDTO(GroupMember member) {
        return new GroupMemberDTO(
                member.getUser().getUsername(),
                member.getRole(),
                member.isUnderReview(),
                member.approvalsMissingToExitUnderReview());
    }
}
