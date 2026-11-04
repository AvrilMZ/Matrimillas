package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CategoryDeletionPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import ar.uba.fi.ingsoft1.product_example.services.GroupCategoryDeletionService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/groups/{groupId}/categories")
@Tag(name = "Group Categories", description = "Operations related to group categories")
public class GroupCategoryController {

    private final GroupService groupService;
    private final UserService userService;
    private final GroupCategoryDeletionService categoryDeletionService;

    @Autowired
    public GroupCategoryController(
            GroupService groupService, UserService userService, GroupCategoryDeletionService categoryDeletionService) {
        this.groupService = groupService;
        this.userService = userService;
        this.categoryDeletionService = categoryDeletionService;
    }

    @GetMapping(produces = "application/json")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "List of categories"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<List<GroupCategoryDTO>> getCategories(
            @PathVariable Long groupId, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        var categories = groupService.getGroupCategoriesForUser(groupId, user.userId());
        return ResponseEntity.ok(categories);
    }

    @GetMapping(produces = "application/json", path = "/{categoryName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Category found"),
                @ApiResponse(responseCode = "404", description = "Group or category not found")
            })
    ResponseEntity<GroupCategoryDTO> getCategory(
            @PathVariable Long groupId, @PathVariable String categoryName, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        var category = groupService.getGroupCategoryForUser(groupId, categoryName, user.userId());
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
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {

        var groupCategoryDTO = groupService.createGroupCategoryAsDTO(groupId, categoryDTO, user.userId());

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
            @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {
        var groupCategoryDTO = groupService.updateGroupCategoryAsDTO(groupId, categoryName, categoryDTO, user.userId());
        return ResponseEntity.ok(groupCategoryDTO);
    }

    @GetMapping(produces = "application/json", path = "/{categoryName}/deletion-preview")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Open tasks that would be moved"),
                @ApiResponse(responseCode = "403", description = "The user is not the admin of the group"),
                @ApiResponse(responseCode = "404", description = "Group or category not found")
            })
    CategoryDeletionPreviewDTO getDeletionPreview(
            @PathVariable Long groupId, @PathVariable String categoryName, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException {
        return categoryDeletionService.getDeletionPreview(groupId, categoryName, user.userId());
    }

    @DeleteMapping(path = "/{categoryName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponses(
            value = {
                @ApiResponse(
                        responseCode = "204",
                        description = "Category deleted, its tasks moved to \"Sin categoria\""),
                @ApiResponse(responseCode = "403", description = "The user is not the admin of the group"),
                @ApiResponse(responseCode = "404", description = "Group or category not found"),
                @ApiResponse(
                        responseCode = "409",
                        description = "The category is used by a combo rule, or it is \"Sin categoria\" with tasks")
            })
    void deleteCategory(
            @PathVariable Long groupId, @PathVariable String categoryName, @AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        categoryDeletionService.deleteCategory(groupId, categoryName, user.userId());
    }
}
