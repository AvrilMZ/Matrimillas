package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.CannotKickSelfException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupKickServiceImpl implements GroupKickService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupService groupService;
    private final GroupMemberSettlementService settlementService;
    private final GroupDissolutionService groupDissolutionService;

    @Override
    public void kickMember(long groupId, Long actorUserId, String targetUsername)
            throws GroupNotFoundException, MissingPermissionsException, CannotKickSelfException,
                    MemberNotFoundException, ConflictException {

        var group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        if (group.isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }

        groupService.requireAdmin(groupId, actorUserId);

        GroupMember target = groupMemberRepository
                .findByGroupIdAndUsernameAndActiveTrue(groupId, targetUsername)
                .orElseThrow(() -> new MemberNotFoundException(groupId, targetUsername));

        if (target.getUser().getId().equals(actorUserId)) {
            throw new CannotKickSelfException();
        }

        double groupBalance = settlementService.calculateCurrentPoints(target);
        double pointsToSettle = Math.max(0, groupBalance);
        settlementService.settle(target, pointsToSettle, GroupExitReason.EXPULSION);

        target.leave();
        groupMemberRepository.save(target);

        groupDissolutionService.dissolveIfNoActiveMembers(groupId);
    }
}
