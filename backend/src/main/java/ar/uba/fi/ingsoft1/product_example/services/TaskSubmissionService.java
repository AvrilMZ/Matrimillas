package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionReviewRequestedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.DuplicateSubmissionException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.SubmissionCooldownException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskSubmissionRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class TaskSubmissionService {

    private final TaskRepository taskRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final GroupService groupService;
    private final TaskEvidenceService taskEvidenceService;
    private final TaskPointsService taskPointsService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TaskSubmissionDTO submitTaskWithUser(Long taskId, TaskSubmissionCreateDTO dto, Long submitterId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException,
                    InvalidEvidenceException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        GroupMember submitter = groupService.requireMember(groupId, submitterId);

        if (task.getStatus() != TaskStatus.ACTIVE) {
            throw new ConflictException("Cannot submit to a non-active task");
        }

        if (task.getParticipants().isEmpty()) {
            throw new ConflictException("This activity has no participants yet.");
        }

        boolean isParticipant = task.getParticipants().stream()
                .anyMatch(participant -> participant.getId().equals(submitter.getId()));
        if (!isParticipant) {
            throw new MissingPermissionsException("Only participants can submit this activity.");
        }

        if (task.getParticipants().size() > task.getMaxParticipants()) {
            throw new ConflictException("The activity participant limit has been exceeded. Evidence was not saved.");
        }

        var pastSubmissions = task.getSubmissions().stream()
                .filter(submission -> submission.getSubmitter().equals(submitter))
                .toList();

        var pendingSubmission = pastSubmissions.stream()
                .filter(submission -> submission.getStatus().equals(TaskSubmissionStatus.PENDING))
                .findFirst();

        if (pendingSubmission.isPresent()) {
            throw new DuplicateSubmissionException(pendingSubmission.get());
        }

        var taskCategory = task.getGroupCategory();
        final var end = Instant.now();

        if (taskCategory.isCooldownEnabled()) {
            var cooldown = taskCategory.getCooldown().get();
            var maxSubmissions = taskCategory.getMaxSubmissions().get();
            var submissionsWithinCooldown =
                    submissionRepository.countSubmissionsByCategoryAndSubmitter_UserIdAndCreatedAtAfter(
                            taskCategory.getName(), submitterId, end.minus(cooldown));

            if (submissionsWithinCooldown >= maxSubmissions) {
                throw new SubmissionCooldownException(
                        "You have reached the maximum number of submissions for this task category within the cooldown period.");
            }
        }

        List<MultipartFile> files = dto.files() == null
                ? List.of()
                : dto.files().stream()
                        .filter(file -> file != null && !file.isEmpty())
                        .toList();
        if (!task.acceptsEvidence() && !files.isEmpty()) {
            throw new InvalidEvidenceException("This task does not accept evidence files.");
        }
        if (task.isEvidenceRequired() && files.isEmpty()) {
            throw new InvalidEvidenceException("At least one evidence file is required for this task");
        }

        List<PreparedEvidence> preparedEvidence = new ArrayList<>();
        for (MultipartFile file : files) {
            EvidenceType evidenceType = taskEvidenceService.determineEvidenceType(file, task.getEvidenceTypes());
            preparedEvidence.add(new PreparedEvidence(file, evidenceType));
        }

        TaskSubmission submission = new TaskSubmission(task, submitter, dto.comment());

        if (submission.getEligibleReviewers().isEmpty()
                && task.getApprovalMethod() != ApprovalMethod.NO_APPROVAL_NEEDED) {
            throw new ConflictException(
                    "There are no members who can review this submission. Assign a reviewer or set the task to require no approval.");
        }

        submission = submissionRepository.save(submission);

        for (PreparedEvidence evidence : preparedEvidence) {
            String evidenceUrl =
                    taskEvidenceService.storeEvidence(submission, evidence.file(), evidence.evidenceType());
            submission.addEvidence(evidence.evidenceType(), evidenceUrl);
        }
        if (!preparedEvidence.isEmpty()) {
            submission = submissionRepository.save(submission);
        }

        taskPointsService.distributePointsIfApproved(submission);

        if (submission.getStatus() == TaskSubmissionStatus.PENDING) {
            eventPublisher.publishEvent(new SubmissionReviewRequestedEvent(submission));
        }

        return TaskSubmissionDTO.fromEntity(submission);
    }

    @Transactional(readOnly = true)
    public List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        groupService.requireMember(groupId, userId);
        return submissionRepository.findByTaskId(taskId).stream()
                .map(TaskSubmissionDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Long getTaskIdForSubmission(Long submissionId) throws NoSuchEntityException {
        var submission =
                submissionRepository.findById(submissionId).orElseThrow(() -> new NoSuchEntityException(submissionId));
        return submission.getTask().getId();
    }

    private record PreparedEvidence(MultipartFile file, EvidenceType evidenceType) {}
}
