package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.favorite.FavoriteTask;
import ar.uba.fi.ingsoft1.product_example.model.favorite.FavoriteTaskMapper;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.favorite.FavoriteTaskDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.FavoriteTaskRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteTaskRepository favoriteRepository;
    private final GroupRepository groupRepository;
    private final TaskRepository taskRepository;
    private final GroupService groupService;

    @Override
    public List<FavoriteTaskDTO> getFavorites(long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember member = requireMemberOfExistingGroup(groupId, userId);
        return favoriteRepository.findByMemberId(member.getId()).stream()
                .filter(favorite -> favorite.getTask().getStatus() != TaskStatus.DELETED)
                .map(FavoriteTaskMapper::toDTO)
                .toList();
    }

    @Override
    public void addFavorite(long groupId, long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember member = requireMemberOfExistingGroup(groupId, userId);
        Task task = findTaskOfGroup(groupId, taskId);
        if (favoriteRepository.existsByMemberIdAndTaskId(member.getId(), task.getId())) {
            return;
        }
        favoriteRepository.save(new FavoriteTask(member, task));
    }

    @Override
    public void removeFavorite(long groupId, long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupMember member = requireMemberOfExistingGroup(groupId, userId);
        favoriteRepository.findByMemberIdAndTaskId(member.getId(), taskId).ifPresent(favoriteRepository::delete);
    }

    private GroupMember requireMemberOfExistingGroup(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
        return groupService.requireMember(groupId, userId);
    }

    private Task findTaskOfGroup(long groupId, long taskId) throws TaskNotFoundException {
        return taskRepository
                .findById(taskId)
                .filter(task -> task.getGroup().getId() == groupId)
                .filter(task -> task.getStatus() != TaskStatus.DELETED)
                .orElseThrow(() -> new TaskNotFoundException("Task " + taskId + " not found in group " + groupId));
    }
}
