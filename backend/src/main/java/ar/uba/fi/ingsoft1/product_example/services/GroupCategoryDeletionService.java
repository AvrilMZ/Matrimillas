package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CategoryDeletionPreviewDTO;

public interface GroupCategoryDeletionService {
    CategoryDeletionPreviewDTO getDeletionPreview(long groupId, String categoryName, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    void deleteCategory(long groupId, String categoryName, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;
}
