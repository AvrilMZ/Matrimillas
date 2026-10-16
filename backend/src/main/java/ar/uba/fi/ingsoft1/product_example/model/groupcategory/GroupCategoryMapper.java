package ar.uba.fi.ingsoft1.product_example.model.groupcategory;

import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import java.util.Optional;

public class GroupCategoryMapper {
    public static GroupCategoryDTO mapToGroupCategoryDTO(GroupCategory entity) {
        return new GroupCategoryDTO(
                entity.getGroup().getId(),
                entity.getName(),
                Optional.ofNullable(entity.getMaxSubmissions()),
                Optional.ofNullable(entity.getCooldown()));
    }
}
