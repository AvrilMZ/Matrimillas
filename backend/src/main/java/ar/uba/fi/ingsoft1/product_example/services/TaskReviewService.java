package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionApprovedEvent;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewRepository;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskSubmissionRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskReviewService {

    private final TaskSubmissionRepository submissionRepository;
    private final TaskReviewRepository reviewRepository;
    private final GroupService groupService;
    private final TaskPointsService taskPointsService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, Long reviewerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        TaskSubmission submission = submissionRepository
                .findById(submissionId)
                .orElseThrow(() -> new TaskSubmissionNotFoundException(submissionId));
        Long groupId = submission.getTask().getGroup().getId();
        TaskSubmissionStatus statusSubmission = submission.getStatus();
        GroupMember reviewerMember = groupService.requireReviewer(groupId, reviewerId);
        GroupMember submitterTask = submission.getSubmitter();

        if (submitterTask.equals(reviewerMember)) {
            throw new InsufficientGroupPermissionsException(
                    "A member cannot review not approve their own task submission");
        }

        if (statusSubmission != TaskSubmissionStatus.PENDING) {
            throw new ConflictException("This task submission has already been resolved.");
        }

        var reviewerUsername = reviewerMember.getUser().getUsername();

        List<GroupMember> eligibleReviewers = submission.getEligibleReviewers();

        boolean isEligible = eligibleReviewers.stream()
                .anyMatch(member -> member.getUser().getUsername().equals(reviewerUsername));

        if (!isEligible) {
            throw new InsufficientGroupPermissionsException("You are not allowed to review this task submission.");
        }

        if (reviewRepository.existsBySubmissionIdAndReviewer_UserId(submissionId, reviewerId)) {
            throw new ConflictException("You've already sent a review for this task submission.");
        }

        TaskReview review = new TaskReview(submission, reviewerMember, dto.result(), dto.comment());
        submission.getReviews().add(review);
        TaskReview savedReview = reviewRepository.save(review);
        submissionRepository.save(submission);

        Instant now = Instant.now();

        if (dto.result() == TaskReviewResult.REJECTED
                && !submitterTask.isUnderReview()
                && submitterTask.consecutiveRejections(now) >= 3) {
            submitterTask.markUnderReview(now);
        }

        if (submission.getStatus() == TaskSubmissionStatus.APPROVED) {
            taskPointsService.distributePointsIfApproved(submission);
            eventPublisher.publishEvent(new SubmissionApprovedEvent(submission));

            if (submitterTask.isUnderReview() && submitterTask.approvalsMissingToExitUnderReview() == 0) {
                submitterTask.clearUnderReview();
            }
        } else if (submission.getStatus() == TaskSubmissionStatus.REJECTED) {
            eventPublisher.publishEvent(new SubmissionRejectedEvent(submission, savedReview));
        }
        return TaskReviewDTO.fromEntity(savedReview);
    }
}
