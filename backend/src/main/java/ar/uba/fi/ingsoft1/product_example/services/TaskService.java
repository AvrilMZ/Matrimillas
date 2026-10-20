package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.SubmissionCooldownException;
import ar.uba.fi.ingsoft1.product_example.schemas.task.*;
import java.util.List;

public interface TaskService {
    Long getGroupIdForTask(Long taskId) throws NoSuchEntityException;

    List<TaskDTO> getTasksForGroupWithUser(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    List<TaskDTO> getTasksForGroupWithUser(Long groupId, TaskFilterDTO filter, Long userId)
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
            throws NoSuchEntityException, MissingPermissionsException, ConflictException, SubmissionCooldownException;

    List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, Long reviewerId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;

    List<HistoricalTaskValuationDTO> getHistoricalTaskValuationsWithUser(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    void createOrUpdateTaskValuation(Long taskId, long value, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;
}
