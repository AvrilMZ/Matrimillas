package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CategoryDeletionPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupCategoryDeletionServiceImpl implements GroupCategoryDeletionService {
    static final String UNCATEGORIZED = "Sin categoria";

    private final GroupRepository groupRepository;
    private final TaskRepository taskRepository;
    private final GroupService groupService;

    @Override
    public CategoryDeletionPreviewDTO getDeletionPreview(long groupId, String categoryName, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        GroupCategory category = requireCategoryAsAdmin(groupId, categoryName, userId);
        long openTasks = tasksOf(category).stream().filter(Task::isOpen).count();
        return new CategoryDeletionPreviewDTO(openTasks);
    }

    @Override
    public void deleteCategory(long groupId, String categoryName, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        GroupCategory category = requireCategoryAsAdmin(groupId, categoryName, userId);
        Group group = category.getGroup();

        if (isUsedByComboRule(group, category)) {
            throw new ConflictException("The category is used by a combo rule. Delete the rule first.");
        }

        List<Task> tasks = tasksOf(category);
        if (!tasks.isEmpty()) {
            if (isUncategorized(category)) {
                throw new ConflictException("\"" + UNCATEGORIZED + "\" cannot be deleted while it has tasks.");
            }
            GroupCategory uncategorized =
                    findCategory(group, UNCATEGORIZED).orElseGet(() -> group.addCategory(UNCATEGORIZED));
            tasks.forEach(task -> task.setCategory(uncategorized));
            groupRepository.flush();
        }

        group.removeCategory(category);
    }

    private GroupCategory requireCategoryAsAdmin(long groupId, String categoryName, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireAdmin(groupId, userId);
        return findCategory(group, categoryName).orElseThrow(() -> new NoSuchEntityException(categoryName));
    }

    private Optional<GroupCategory> findCategory(Group group, String categoryName) {
        return group.getCategories().stream()
                .filter(category -> category.getName().equalsIgnoreCase(categoryName))
                .findFirst();
    }

    private List<Task> tasksOf(GroupCategory category) {
        return taskRepository.findAllByGroupIdAndCategoryName(
                category.getGroup().getId(), category.getName());
    }

    private boolean isUsedByComboRule(Group group, GroupCategory category) {
        return group.getBonusRules().stream()
                .filter(ComboRule.class::isInstance)
                .map(ComboRule.class::cast)
                .anyMatch(rule -> rule.getGroupCategory().getName().equals(category.getName()));
    }

    private boolean isUncategorized(GroupCategory category) {
        return category.getName().equalsIgnoreCase(UNCATEGORIZED);
    }
}
