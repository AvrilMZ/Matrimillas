package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionReviewRequestedEvent;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionAppealDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskSubmissionRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class TaskAppealService {

    private final TaskSubmissionRepository submissionRepository;
    private final GroupService groupService;
    private final TaskEvidenceService taskEvidenceService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, InvalidEvidenceException {
        TaskSubmission appealedSubmission = submissionRepository
                .findById(appealedSubmissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(appealedSubmissionId));
        Long groupId = appealedSubmission.getTask().getGroup().getId();
        var member = groupService.requireMember(groupId, userId);

        if (!member.getUser()
                .getUsername()
                .equals(appealedSubmission.getSubmitter().getUser().getUsername())) {
            throw new MissingPermissionsException("Only the submitter can appeal for this task submission.");
        }

        if (appealedSubmission.getStatus() != TaskSubmissionStatus.REJECTED) {
            throw new ConflictException("You cannot appeal for a non rejected submission.");
        }

        if (appealedSubmission.getAppealOf() != null) {
            throw new ConflictException("The rejection of an appeal is final.");
        }

        if (submissionRepository.existsByAppealOfId(appealedSubmissionId)) {
            throw new ConflictException("You have already appealed for this task submission.");
        }

        Task task = appealedSubmission.getTask();
        List<MultipartFile> files = dto.files() == null
                ? List.of()
                : dto.files().stream()
                        .filter(file -> file != null && !file.isEmpty())
                        .toList();
        if (!files.isEmpty() && !task.acceptsEvidence()) {
            throw new InvalidEvidenceException("This task does not accept evidence files.");
        }

        List<PreparedEvidence> preparedEvidence = new ArrayList<>();
        for (MultipartFile file : files) {
            EvidenceType evidenceType = taskEvidenceService.determineEvidenceType(file, task.getEvidenceTypes());
            preparedEvidence.add(new PreparedEvidence(file, evidenceType));
        }

        String comment = appealedSubmission.getComment();
        if (dto.comment() != null && !dto.comment().isBlank()) {
            comment = dto.comment();
        }

        TaskSubmission appeal = submissionRepository.save(new TaskSubmission(appealedSubmission, comment));

        for (PreparedEvidence evidence : preparedEvidence) {
            String evidenceUrl = taskEvidenceService.storeEvidence(appeal, evidence.file(), evidence.evidenceType());
            appeal.addEvidence(evidence.evidenceType(), evidenceUrl);
        }
        if (!preparedEvidence.isEmpty()) {
            appeal = submissionRepository.save(appeal);
        }

        eventPublisher.publishEvent(new SubmissionReviewRequestedEvent(appeal));
        return TaskSubmissionDTO.fromEntity(appeal);
    }

    private record PreparedEvidence(MultipartFile file, EvidenceType evidenceType) {}
}
