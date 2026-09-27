package ar.uba.fi.ingsoft1.product_example.groups;

public record GroupMemberDTO(String username, GroupRole role) {
    public GroupMemberDTO(GroupMember member) {
        this(member.getUsername(), member.getRole());
    }
}
