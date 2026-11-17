package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.SubmissionCooldownException;
import ar.uba.fi.ingsoft1.product_example.schemas.common.PagedResponse;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.HistoricalTaskValuationDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionAppealDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskManagementService taskManagementService;
    private final TaskParticipationService taskParticipationService;
    private final TaskSubmissionService taskSubmissionService;
    private final TaskAppealService taskAppealService;
    private final TaskReviewService taskReviewService;
    private final TaskValuationService taskValuationService;

    @Override
    public Long getTaskIdForSubmission(Long submissionId) throws NoSuchEntityException {
        return taskSubmissionService.getTaskIdForSubmission(submissionId);
    }

    @Override
    public Long getGroupIdForTask(Long taskId) throws NoSuchEntityException {
        return taskManagementService.getGroupIdForTask(taskId);
    }

    @Override
    public PagedResponse<TaskDTO> getTasksForGroupWithUser(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return taskManagementService.getTasksForGroupWithUser(groupId, userId);
    }

    @Override
    public PagedResponse<TaskDTO> getTasksForGroupWithUser(
            Long groupId, TaskFilterDTO filter, Long userId, int page, int size)
            throws NoSuchEntityException, MissingPermissionsException {
        return taskManagementService.getTasksForGroupWithUser(groupId, filter, userId, page, size);
    }

    @Override
    public TaskDTO createTaskWithUser(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return taskManagementService.createTaskWithUser(groupId, creatorId, createTaskDTO);
    }

    @Override
    public TaskDTO assignParticipantWithUser(Long taskId, String username, Long assignerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return taskParticipationService.assignParticipantWithUser(taskId, username, assignerId);
    }

    @Override
    public void seedTasksForGroup(Long groupId, Long creatorId) throws NoSuchEntityException {
        taskManagementService.seedTasksForGroup(groupId, creatorId);
    }

    @Override
    public TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return taskManagementService.updateTaskWithUser(taskId, modifyTaskDTO, userId);
    }

    @Override
    public void deleteTaskWithUser(Long taskId, Long userId) throws NoSuchEntityException, MissingPermissionsException {
        taskManagementService.deleteTaskWithUser(taskId, userId);
    }

    @Override
    public TaskSubmissionDTO submitTaskWithUser(Long taskId, TaskSubmissionCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException,
                    InvalidEvidenceException {
        return taskSubmissionService.submitTaskWithUser(taskId, dto, userId);
    }

    @Override
    public List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return taskSubmissionService.getSubmissionsByTask(taskId, userId);
    }

    @Override
    public TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, Long reviewerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        return taskReviewService.reviewSubmission(submissionId, dto, reviewerId);
    }

    @Override
    public TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, InvalidEvidenceException {
        return taskAppealService.submitAppeal(appealedSubmissionId, dto, userId);
    }

    @Override
    public List<HistoricalTaskValuationDTO> getHistoricalTaskValuationsWithUser(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        return taskValuationService.getHistoricalTaskValuationsWithUser(taskId, userId);
    }

    @Override
    public void createOrUpdateTaskValuation(Long taskId, long value, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        taskValuationService.createOrUpdateTaskValuation(taskId, value, userId);
    }
}
