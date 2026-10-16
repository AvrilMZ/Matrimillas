package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.*;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional
    ActivityDTO create(Long groupId, ActivityCreateDTO dto, String username)
            throws GroupNotFoundException, UserNotFoundException, MissingPermissionsException;

    /**
     * Devuelve todas las actividades activas de un grupo,
     * incluyendo las predefinidas que se seedearon al crear el grupo.
     *
     * @param groupId ID del grupo
     * @return lista de actividades del grupo
     * @throws GroupNotFoundException si el grupo no existe
     * @throws MissingPermissionsException si el usuario no pertenece al grupo
     */
    List<ActivityDTO> listByGroup(Long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException;

    /**
     * Elimina una actividad. Solo puede eliminarla el creador de la actividad
     * o un administrador del grupo. Las actividades COMPLETED no pueden eliminarse.
     *
     * @param groupId    ID del grupo
     * @param activityId ID de la actividad a eliminar
     * @param username   username del usuario que solicita la eliminación
     * @throws ActivityNotFoundException    si la actividad no existe
     * @throws ActivityNotDeletableException si la actividad está completada
     * @throws ActivityNotOwnedException    si el usuario no tiene permiso
     * @throws UserNotFoundException        si el usuario no existe
     */
    @Transactional
    void delete(Long groupId, Long activityId, String username)
            throws ActivityNotFoundException, ActivityNotDeletableException, ActivityNotOwnedException,
                    UserNotFoundException, GroupNotFoundException, MissingPermissionsException;

    /**
     * Seedea las actividades predefinidas del catalogo en un grupo recién creado.
     *
     * @param groupId ID del grupo
     */
    @Transactional
    void seedCatalogForGroup(Long groupId) throws GroupNotFoundException;

    /**
     * Devuelve el catalogo de actividades predefinidas de la plataforma.
     *
     * @return lista de actividades predefinidas
     */
    List<ActivityDTO> getCatalog();

    TaskSubmissionDTO submitTask(Long groupId, Long activityId, TaskSubmissionCreateDTO dto, String username)
            throws GroupNotFoundException, ActivityNotFoundException, UserNotFoundException,
                    MissingPermissionsException;

    List<TaskSubmissionDTO> getSubmissionsByActivity(Long groupId, Long activityId, String username)
            throws GroupNotFoundException, ActivityNotFoundException, MissingPermissionsException;

    TaskReviewDTO reviewSubmission(Long groupId, Long submissionId, TaskReviewCreateDTO dto, String reviewerUsername)
            throws GroupNotFoundException, NoSuchEntityException, MissingPermissionsException, ConflictException;
}
