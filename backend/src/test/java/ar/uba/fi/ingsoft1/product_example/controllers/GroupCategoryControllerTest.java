package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CategoryDeletionPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.services.GroupCategoryDeletionService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = GroupCategoryController.class)
@Import({SecurityConfig.class, JwtService.class})
class GroupCategoryControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final String CATEGORY_NAME = "Chores";
    private static final String CATEGORIES_URL = "/groups/1/categories";
    private static final String CATEGORY_URL = CATEGORIES_URL + "/" + CATEGORY_NAME;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private GroupCategoryDeletionService categoryDeletionService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveUser() throws Exception {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
        when(userService.getUserIdByUsername(any())).thenReturn(1L);
    }

    private GroupCategoryDTO categoryDTO() {
        return new GroupCategoryDTO(GROUP_ID, CATEGORY_NAME, Optional.of(3), Optional.of(Duration.ofHours(1)));
    }

    @Test
    @WithMockUser
    void getCategoriesReturnsOk() throws Exception {
        when(groupService.getGroupCategoriesForUser(eq(GROUP_ID), any())).thenReturn(List.of(categoryDTO()));

        mockMvc.perform(get(CATEGORIES_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].groupId").value(1),
                        jsonPath("$[0].name").value(CATEGORY_NAME),
                        jsonPath("$[0].maxSubmissions").value(3));
    }

    @Test
    @WithMockUser
    void getCategoryReturnsOk() throws Exception {
        when(groupService.getGroupCategoryForUser(eq(GROUP_ID), eq(CATEGORY_NAME), any()))
                .thenReturn(categoryDTO());

        mockMvc.perform(get(CATEGORY_URL))
                .andExpectAll(status().isOk(), jsonPath("$.name").value(CATEGORY_NAME));
    }

    @Test
    @WithMockUser
    void getMissingCategoryReturnsNotFound() throws Exception {
        when(groupService.getGroupCategoryForUser(eq(GROUP_ID), eq(CATEGORY_NAME), any()))
                .thenThrow(new NoSuchEntityException(CATEGORY_NAME));

        mockMvc.perform(get(CATEGORY_URL)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void createCategoryReturnsCreatedAndLocation() throws Exception {
        when(groupService.createGroupCategoryAsDTO(eq(GROUP_ID), any(), any())).thenReturn(categoryDTO());

        mockMvc.perform(post(CATEGORIES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Chores\",\"maxSubmissions\":3,\"cooldown\":\"PT1H\"}"))
                .andExpectAll(
                        status().isCreated(),
                        header().string("Location", CATEGORY_URL),
                        jsonPath("$.name").value(CATEGORY_NAME));
    }

    @Test
    @WithMockUser
    void createCategoryWithInvalidNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post(CATEGORIES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());

        verify(groupService, never()).createGroupCategoryAsDTO(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser
    void createDuplicateCategoryReturnsConflict() throws Exception {
        when(groupService.createGroupCategoryAsDTO(eq(GROUP_ID), any(), any()))
                .thenThrow(new DuplicateEntityException(CATEGORY_NAME));

        mockMvc.perform(post(CATEGORIES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Chores\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser
    void updateCategoryReturnsOk() throws Exception {
        when(groupService.updateGroupCategoryAsDTO(eq(GROUP_ID), eq(CATEGORY_NAME), any(), any()))
                .thenReturn(categoryDTO());

        mockMvc.perform(patch(CATEGORY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Chores\",\"maxSubmissions\":3}"))
                .andExpectAll(status().isOk(), jsonPath("$.name").value(CATEGORY_NAME));
    }

    @Test
    @WithMockUser
    void updateMissingCategoryReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException(CATEGORY_NAME))
                .when(groupService)
                .updateGroupCategoryAsDTO(eq(GROUP_ID), eq(CATEGORY_NAME), any(), any());

        mockMvc.perform(patch(CATEGORY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxSubmissions\":3}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void updateCategoryWithDuplicateNameReturnsConflict() throws Exception {
        doThrow(new DuplicateEntityException(CATEGORY_NAME))
                .when(groupService)
                .updateGroupCategoryAsDTO(eq(GROUP_ID), eq(CATEGORY_NAME), any(), any());

        mockMvc.perform(patch(CATEGORY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Chores\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser
    void getDeletionPreviewReturnsOpenTasks() throws Exception {
        when(categoryDeletionService.getDeletionPreview(eq(GROUP_ID), eq(CATEGORY_NAME), any()))
                .thenReturn(new CategoryDeletionPreviewDTO(3));

        mockMvc.perform(get(CATEGORY_URL + "/deletion-preview"))
                .andExpectAll(status().isOk(), jsonPath("$.openTasks").value(3));
    }

    @Test
    @WithMockUser
    void getDeletionPreviewAsNonAdminReturnsForbidden() throws Exception {
        when(categoryDeletionService.getDeletionPreview(eq(GROUP_ID), eq(CATEGORY_NAME), any()))
                .thenThrow(new InsufficientGroupPermissionsException("Only the admin can do this action"));

        mockMvc.perform(get(CATEGORY_URL + "/deletion-preview")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void deleteCategoryReturnsNoContent() throws Exception {
        mockMvc.perform(delete(CATEGORY_URL)).andExpect(status().isNoContent());

        verify(categoryDeletionService).deleteCategory(eq(GROUP_ID), eq(CATEGORY_NAME), any());
    }

    @Test
    @WithMockUser
    void deleteCategoryAsNonAdminReturnsForbidden() throws Exception {
        doThrow(new InsufficientGroupPermissionsException("Only the admin can do this action"))
                .when(categoryDeletionService)
                .deleteCategory(eq(GROUP_ID), eq(CATEGORY_NAME), any());

        mockMvc.perform(delete(CATEGORY_URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void deleteMissingCategoryReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException(CATEGORY_NAME))
                .when(categoryDeletionService)
                .deleteCategory(eq(GROUP_ID), eq(CATEGORY_NAME), any());

        mockMvc.perform(delete(CATEGORY_URL)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void deleteBlockedCategoryReturnsConflict() throws Exception {
        doThrow(new ConflictException("The category is used by a combo rule. Delete the rule first."))
                .when(categoryDeletionService)
                .deleteCategory(eq(GROUP_ID), eq(CATEGORY_NAME), any());

        mockMvc.perform(delete(CATEGORY_URL))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.detail").value("The category is used by a combo rule. Delete the rule first."));
    }
}
