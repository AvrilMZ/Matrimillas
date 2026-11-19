package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupInvitationRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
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
            settlementService.settle(member, GroupExitReason.GROUP_DISSOLUTION);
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
}
