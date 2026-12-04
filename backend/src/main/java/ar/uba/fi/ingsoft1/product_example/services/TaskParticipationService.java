package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskParticipantRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskParticipationService {

    private final TaskRepository taskRepository;
    private final GroupService groupService;
    private final GroupMemberRepository groupMemberRepository;
    private final TaskParticipantRepository taskParticipantRepository;
    private final TaskDtoAssembler taskDtoAssembler;

    @Transactional
    public TaskDTO assignParticipantWithUser(Long taskId, String username, Long assignerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        Task task = taskRepository.findByIdForUpdate(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember assigner = groupService.requireMember(groupId, assignerId);

        if (task.getStatus() != TaskStatus.ACTIVE) {
            throw new ConflictException("Participants can only be assigned to active activities.");
        }

        GroupMember target = assigner;
        if (username != null && !username.equals(assigner.getUser().getUsername())) {
            if (!task.getCreator().getId().equals(assigner.getId())) {
                throw new MissingPermissionsException("Only the activity creator can assign another participant.");
            }
            target = groupMemberRepository
                    .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                    .orElseThrow(() -> new NoSuchEntityException(username));
        }

        final GroupMember resolvedTarget = target;
        boolean alreadyAssigned = task.getParticipants().stream()
                .anyMatch(member -> member.getId().equals(resolvedTarget.getId()));
        if (alreadyAssigned) {
            return taskDtoAssembler.toDto(task, assigner);
        }

        GroupMember targetParticipant = groupMemberRepository
                .findByIdForUpdate(resolvedTarget.getId())
                .orElseThrow(() -> new NoSuchEntityException(
                        username != null ? username : resolvedTarget.getUser().getUsername()));
        addParticipantToTask(task, targetParticipant);
        return taskDtoAssembler.toDto(taskRepository.save(task), assigner);
    }

    public void addParticipantToTask(Task task, GroupMember participant) throws ConflictException {
        ensureCategoryCooldownElapsed(task.getGroupCategory(), participant);
        if (!task.addParticipant(participant)) {
            throw new ConflictException("This activity has reached its maximum participant capacity.");
        }
    }

    public void ensureCategoryCooldownElapsed(GroupCategory category, GroupMember participant)
            throws ConflictException {
        var cooldownOpt = category.getCooldown();
        if (cooldownOpt.isEmpty()) {
            return;
        }

        Duration cooldown = cooldownOpt.get();
        if (cooldown.isZero() || cooldown.isNegative()) {
            return;
        }

        var lastAssignment = taskParticipantRepository.findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
                participant, category);
        if (lastAssignment.isEmpty()) {
            return;
        }

        Instant availableAt = lastAssignment.get().getAssignedAt().plus(cooldown);
        Duration remaining = Duration.between(Instant.now(), availableAt);
        if (!remaining.isNegative() && !remaining.isZero()) {
            throw new ConflictException(
                    "You can join another activity in this category in " + formatRemainingTime(remaining) + ".");
        }
    }

    private String formatRemainingTime(Duration remaining) {
        long seconds = remaining.getSeconds() + (remaining.getNano() > 0 ? 1 : 0);
        long days = seconds / 86_400;
        long hours = (seconds % 86_400) / 3_600;
        long minutes = (seconds % 3_600) / 60;
        long remainingSeconds = seconds % 60;
        List<String> parts = new ArrayList<>();
        if (days > 0) {
            parts.add(days + (days == 1 ? " day" : " days"));
        }
        if (hours > 0) {
            parts.add(hours + (hours == 1 ? " hour" : " hours"));
        }
        if (minutes > 0) {
            parts.add(minutes + (minutes == 1 ? " minute" : " minutes"));
        }
        if (remainingSeconds > 0 || parts.isEmpty()) {
            parts.add(remainingSeconds + (remainingSeconds == 1 ? " second" : " seconds"));
        }
        return String.join(", ", parts);
    }
}
