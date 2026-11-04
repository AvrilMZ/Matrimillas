package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.favorite.FavoriteTaskDTO;
import java.util.List;

public interface FavoriteService {

    List<FavoriteTaskDTO> getFavorites(long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    void addFavorite(long groupId, long taskId, Long userId) throws NoSuchEntityException, MissingPermissionsException;

    void removeFavorite(long groupId, long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;
}
