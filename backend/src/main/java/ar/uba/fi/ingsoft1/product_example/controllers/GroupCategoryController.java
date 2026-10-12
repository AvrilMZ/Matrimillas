package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupService;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategoryMapper;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/groups/{groupId}/categories")
@Tag(name = "Group Categories", description = "Operations related to group categories")
public class GroupCategoryController {

    private final GroupService groupService;

    @Autowired
    public GroupCategoryController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping(produces = "application/json")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "List of categories"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<List<GroupCategoryDTO>> getCategories(@PathVariable Long groupId) throws NoSuchEntityException {
        var categories = groupService.getGroupCategories(groupId, GroupCategoryMapper::mapToGroupCategoryDTO);
        return ResponseEntity.ok(categories);
    }

    @GetMapping(produces = "application/json", path = "/{categoryName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Category found"),
                @ApiResponse(responseCode = "404", description = "Group or category not found")
            })
    ResponseEntity<GroupCategoryDTO> getCategory(@PathVariable Long groupId, @PathVariable String categoryName)
            throws NoSuchEntityException {
        var category = groupService.getGroupCategory(groupId, categoryName, GroupCategoryMapper::mapToGroupCategoryDTO);
        return ResponseEntity.ok(category);
    }

    @PostMapping(produces = "application/json")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "201", description = "Category created"),
                @ApiResponse(responseCode = "404", description = "Group not found")
            })
    ResponseEntity<GroupCategoryDTO> createCategory(
            @PathVariable Long groupId, @Valid @RequestBody CreateGroupCategoryDTO categoryDTO)
            throws NoSuchEntityException, DuplicateEntityException {

        var groupCategoryDTO =
                groupService.createGroupCategory(groupId, categoryDTO, GroupCategoryMapper::mapToGroupCategoryDTO);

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
            @Valid @RequestBody ModifyGroupCategory categoryDTO)
            throws NoSuchEntityException, DuplicateEntityException {
        var groupCategoryDTO = groupService.updateGroupCategory(
                groupId, categoryName, categoryDTO, GroupCategoryMapper::mapToGroupCategoryDTO);
        return ResponseEntity.ok(groupCategoryDTO);
    }
}
