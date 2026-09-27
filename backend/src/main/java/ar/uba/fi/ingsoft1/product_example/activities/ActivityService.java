package ar.uba.fi.ingsoft1.product_example.activities;

import java.util.List;

public interface ActivityService {

    /**
     * Crea una nueva actividad asociada a un grupo.
     * El estado inicial de la actividad es ACTIVE.
     *
     * @param groupId ID del grupo al que pertenece la actividad
     * @param dto     datos de la actividad a crear
     * @param username username del usuario que crea la actividad
     * @return la actividad creada
     */
    ActivityDTO create(Long groupId, ActivityCreateDTO dto, String username);

    /**
     * Devuelve todas las actividades activas de un grupo,
     * incluyendo las predefinidas que se seedearon al crear el grupo.
     *
     * @param groupId ID del grupo
     * @return lista de actividades del grupo
     */
    List<ActivityDTO> listByGroup(Long groupId);

    /**
     * Elimina una actividad. Solo puede eliminarla el creador de la actividad
     * o el creador del grupo. Las actividades COMPLETED no pueden eliminarse.
     *
     * @param groupId    ID del grupo
     * @param activityId ID de la actividad a eliminar
     * @param username   username del usuario que solicita la eliminación
     * @throws ActivityNotFoundException    si la actividad no existe
     * @throws ActivityNotDeletableException si la actividad está completada
     * @throws ActivityNotOwnedException    si el usuario no tiene permiso
     */
    void delete(Long groupId, Long activityId, String username);

    /**
     * Seedea las actividades predefinidas del catalogo en un grupo recién creado.
     *
     * @param groupId ID del grupo
     */
    void seedCatalogForGroup(Long groupId);

    /**
     * Devuelve el catalogo de actividades predefinidas de la plataforma.
     *
     * @return lista de actividades predefinidas
     */
    List<ActivityDTO> getCatalog();
}
