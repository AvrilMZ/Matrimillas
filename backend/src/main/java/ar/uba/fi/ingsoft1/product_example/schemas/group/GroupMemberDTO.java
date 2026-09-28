package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;

public record GroupMemberDTO(String username, GroupRole role) {
    public GroupMemberDTO(GroupMember member) {
        this(member.getUsername(), member.getRole());
    }
}
