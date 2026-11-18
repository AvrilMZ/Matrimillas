package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupInvitationRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GroupDissolutionService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final TaskRepository taskRepository;
    private final GroupInvitationRepository groupInvitationRepository;
    private final GroupMemberSettlementService settlementService;
    private final GroupMemberSettlementRepository settlementRepository;
    private final PointMovementRepository pointMovementRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public boolean dissolveIfNoActiveMembers(long groupId) {
        Group group = groupRepository.findByIdForUpdate(groupId).orElse(null);
        if (group == null || group.isDissolved()) {
            return false;
        }
        if (groupMemberRepository.countByGroupIdAndActiveTrue(groupId) > 0) {
            return false;
        }
        dissolveLockedGroup(group, Instant.now());
        return true;
    }

    @Transactional
    public boolean dissolveGroup(long groupId) {
        Group group = groupRepository.findByIdForUpdate(groupId).orElse(null);
        if (group == null || group.isDissolved()) {
            return false;
        }
        dissolveLockedGroup(group, Instant.now());
        return true;
    }

    private void dissolveLockedGroup(Group group, Instant now) {
        if (group.isDissolved()) {
            return;
        }

        List<GroupMember> activeMembers = groupMemberRepository.findByGroupIdAndActiveTrue(group.getId());
        for (GroupMember member : activeMembers) {
            settleForDissolution(member);
            member.leave();
        }
        if (!activeMembers.isEmpty()) {
            groupMemberRepository.saveAll(activeMembers);
        }

        Date deletedAt = Date.from(now);
        List<Task> tasks = taskRepository.findAllByGroupId(group.getId());
        for (Task task : tasks) {
            task.setDeletedAt(deletedAt);
        }
        if (!tasks.isEmpty()) {
            taskRepository.saveAll(tasks);
        }

        groupInvitationRepository
                .findPendingByGroupId(group.getId(), now)
                .forEach(invitation -> invitation.expireNow(now));

        group.dissolve(now);
        groupRepository.save(group);
        auditLogService.recordGroupDissolved(group, now);
    }

    private void settleForDissolution(GroupMember member) {
        double balance = settlementService.calculateCurrentPoints(member);
        if (balance > 0) {
            member.getUser().losePoints(balance);
        } else if (balance < 0) {
            member.getUser().credit(-balance);
        }
        pointMovementRepository.clearRemainingPointsByMemberId(member.getId());
        settlementRepository.save(
                new GroupMemberSettlement(member, Math.max(balance, 0), GroupExitReason.GROUP_DISSOLUTION));
    }
}
