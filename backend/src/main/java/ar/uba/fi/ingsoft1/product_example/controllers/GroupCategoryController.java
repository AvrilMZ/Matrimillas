package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/groups/{groupId}/categories")
@Tag(name = "Group Categories", description = "Operations related to group categories")
public class GroupCategoryController {

    private final GroupService groupService;
    private final UserService userService;

    @Autowired
    public GroupCategoryController(GroupService groupService, UserService userService) {
        this.groupService = groupService;
        this.userService = userService;
    }

    @GetMapping(produces = "application/json")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "List of categories"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<List<GroupCategoryDTO>> getCategories(@PathVariable Long groupId, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        var categories = groupService.getGroupCategoriesForUser(
                groupId, userService.getUserIdByUsername(authentication.getName()));
        return ResponseEntity.ok(categories);
    }

    @GetMapping(produces = "application/json", path = "/{categoryName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Category found"),
                @ApiResponse(responseCode = "404", description = "Group or category not found")
            })
    ResponseEntity<GroupCategoryDTO> getCategory(
            @PathVariable Long groupId, @PathVariable String categoryName, Authentication authentication)
            throws NoSuchEntityException, MissingPermissionsException, UserNotFoundException {
        var category = groupService.getGroupCategoryForUser(
                groupId, categoryName, userService.getUserIdByUsername(authentication.getName()));
        return ResponseEntity.ok(category);
    }

    @PostMapping(produces = "application/json")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Category created"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<GroupCategoryDTO> createCategory(
            @PathVariable Long groupId,
            @Valid @RequestBody CreateGroupCategoryDTO categoryDTO,
            Authentication authentication)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException, UserNotFoundException {

        var groupCategoryDTO = groupService.createGroupCategoryAsDTO(
                groupId, categoryDTO, userService.getUserIdByUsername(authentication.getName()));

        return ResponseEntity.created(URI.create("/groups/" + groupId + "/categories/" + groupCategoryDTO.name()))
                .body(groupCategoryDTO);
    }

    @PatchMapping(produces = "application/json", path = "/{categoryName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Category updated"),
                @ApiResponse(responseCode = "404", description = "Group or category not found")
            })
    ResponseEntity<GroupCategoryDTO> updateCategory(
            @PathVariable Long groupId,
            @PathVariable String categoryName,
            @Valid @RequestBody ModifyGroupCategory categoryDTO,
            Authentication authentication)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException, UserNotFoundException {
        var groupCategoryDTO = groupService.updateGroupCategoryAsDTO(
                groupId, categoryName, categoryDTO, userService.getUserIdByUsername(authentication.getName()));
        return ResponseEntity.ok(groupCategoryDTO);
    }
}
