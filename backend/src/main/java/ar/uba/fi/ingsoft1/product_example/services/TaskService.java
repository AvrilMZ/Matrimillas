package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.SubmissionCooldownException;
import ar.uba.fi.ingsoft1.product_example.schemas.common.PagedResponse;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import ar.uba.fi.ingsoft1.product_example.schemas.task.CreateTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.ModifyTaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskFilterDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskReviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionAppealDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskSubmissionDTO;
import java.util.List;

public interface TaskService {
    Long getTaskIdForSubmission(Long submissionId) throws NoSuchEntityException;

    Long getGroupIdForTask(Long taskId) throws NoSuchEntityException;

    PagedResponse<TaskDTO> getTasksForGroupWithUser(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    PagedResponse<TaskDTO> getTasksForGroupWithUser(Long groupId, TaskFilterDTO filter, Long userId, int page, int size)
            throws NoSuchEntityException, MissingPermissionsException;

    TaskDTO createTaskWithUser(Long groupId, Long creatorId, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;

    TaskDTO assignParticipantWithUser(Long taskId, String username, Long assignerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;

    void seedTasksForGroup(Long groupId, Long creatorId) throws NoSuchEntityException;

    TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    void deleteTaskWithUser(Long taskId, Long userId) throws NoSuchEntityException, MissingPermissionsException;

    TaskSubmissionDTO submitTaskWithUser(Long taskId, TaskSubmissionCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException,
                    InvalidEvidenceException;

    List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, Long reviewerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;

    TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, InvalidEvidenceException;

    List<HistoricalTaskValuationDTO> getHistoricalTaskValuationsWithUser(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    void createOrUpdateTaskValuation(Long taskId, long value, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;
}
