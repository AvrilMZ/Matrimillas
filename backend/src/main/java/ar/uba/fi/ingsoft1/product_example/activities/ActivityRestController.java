package ar.uba.fi.ingsoft1.product_example.activities;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
            //  Algo como: Long userId = ((JwtUserDetails) authentication.getPrincipal()).getId();
            @RequestParam Long userId
    ) {
        return activityService.create(groupId, dto, userId);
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
            @RequestParam Long userId
    ) {
        activityService.delete(groupId, activityId, userId);
    }

    @GetMapping("/activities/catalog")
    public List<ActivityDTO> getCatalog() {
        return activityService.getCatalog();
    }

}