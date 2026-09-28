package ar.uba.fi.ingsoft1.product_example.activities;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
public class ActivityRestController {

    private final ActivityService activityService;

    public ActivityRestController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping("/groups/{groupId}/activities")
    @ResponseStatus(HttpStatus.CREATED)
    public ActivityDTO create(
            @PathVariable Long groupId,
            @Valid @RequestBody ActivityCreateDTO dto,
            // TODO: Reemplazar por extraccion desde JWT cuando se pueda
            //  Algo como: String username = authentication.getName();
            @RequestParam String username) {
        return activityService.create(groupId, dto, username);
    }

    @GetMapping("/groups/{groupId}/activities")
    public List<ActivityDTO> listByGroup(@PathVariable Long groupId) {
        return activityService.listByGroup(groupId);
    }

    @DeleteMapping("/groups/{groupId}/activities/{activityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long groupId,
            @PathVariable Long activityId,
            // TODO: Reemplazar por extracción desde JWT cuando se pueda.
            //  Algo como: String username = authentication.getName();
            @RequestParam String username) {
        activityService.delete(groupId, activityId, username);
    }

    @GetMapping("/activities/catalog")
    public List<ActivityDTO> getCatalog() {
        return activityService.getCatalog();
    }
}
