package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotLeaveGroupException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupLeavePreviewDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupLeaveServiceImpl implements GroupLeaveService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupMemberSettlementService settlementService;
    private final GroupDissolutionService groupDissolutionService;

    @Override
    public void leaveGroup(long groupId, Long userId, String newOwnerUsername)
            throws GroupNotFoundException, MissingPermissionsException, CannotLeaveGroupException,
                    MemberNotFoundException, ConflictException {
        var group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        if (group.isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }

        GroupMember member = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        if (groupMemberRepository.countByGroupIdAndActiveTrue(groupId) <= 1) {
            groupDissolutionService.dissolveGroup(groupId);
            return;
        }

        double groupBalance = settlementService.calculateCurrentPoints(member);
        if (member.getUser().getBalance() < 0) {
            throw new CannotLeaveGroupException("You have a negative balance and cannot leave the group");
        }
        if (groupBalance < 0) {
            throw new CannotLeaveGroupException("Your balance in this group is negative, so you cannot leave it");
        }

        if (member.isAdmin()) {
            transferAdminRole(groupId, member, newOwnerUsername);
        }

        settlementService.settle(member, groupBalance, GroupExitReason.VOLUNTARY_LEAVE);
        member.leave();
        groupMemberRepository.save(member);

        groupDissolutionService.dissolveIfNoActiveMembers(groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupLeavePreviewDTO getLeavePreview(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        var group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        if (group.isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }

        GroupMember member = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        return new GroupLeavePreviewDTO(settlementService.calculateCurrentPoints(member));
    }

    private void transferAdminRole(long groupId, GroupMember currentAdmin, String newOwnerUsername)
            throws CannotLeaveGroupException, MemberNotFoundException {
        if (newOwnerUsername == null || newOwnerUsername.isBlank()) {
            throw new CannotLeaveGroupException("You must select a new owner before leaving the group");
        }

        GroupMember newOwner = groupMemberRepository
                .findByGroupIdAndUsernameAndActiveTrue(groupId, newOwnerUsername)
                .orElseThrow(() -> new MemberNotFoundException(groupId, newOwnerUsername));

        if (newOwner.getId().equals(currentAdmin.getId())) {
            throw new CannotLeaveGroupException("The new owner must be a different member of the group");
        }

        newOwner.changeRole(GroupRole.ADMIN);
        groupMemberRepository.save(newOwner);
    }
}
