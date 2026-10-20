package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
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
    Long getGroupIdForTask(Long taskId) throws NoSuchEntityException;

    List<TaskDTO> getTasksForGroupWithUser(Long groupId, String username)
            throws NoSuchEntityException, MissingPermissionsException;

    List<TaskDTO> getTasksForGroupWithUser(Long groupId, TaskFilterDTO filter, String username)
            throws NoSuchEntityException, MissingPermissionsException;

    TaskDTO createTaskWithUser(Long groupId, String creatorUsername, CreateTaskDTO createTaskDTO)
            throws NoSuchEntityException, MissingPermissionsException;

    void seedTasksForGroup(Long groupId, String creatorUsername) throws NoSuchEntityException;

    TaskDTO updateTaskWithUser(Long taskId, ModifyTaskDTO modifyTaskDTO, String username)
            throws NoSuchEntityException, MissingPermissionsException;

    void deleteTaskWithUser(Long taskId, String username) throws NoSuchEntityException, MissingPermissionsException;

    TaskSubmissionDTO submitTask(Long taskId, TaskSubmissionCreateDTO dto, String username)
            throws NoSuchEntityException, MissingPermissionsException;

    List<TaskSubmissionDTO> getSubmissionsByTask(Long taskId, String username)
            throws NoSuchEntityException, MissingPermissionsException;

    TaskReviewDTO reviewSubmission(Long submissionId, TaskReviewCreateDTO dto, String reviewerUsername)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;

    TaskSubmissionDTO submitAppeal(Long appealedSubmissionId, TaskSubmissionAppealDTO dto, String username)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;
}
