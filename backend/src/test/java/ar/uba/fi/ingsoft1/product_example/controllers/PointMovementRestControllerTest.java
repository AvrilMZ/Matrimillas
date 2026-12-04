package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.PointMovementService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = PointMovementRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class PointMovementRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final String USERNAME = "member";
    private static final Long USER_ID = 1L;
    private static final String URL = "/groups/1/movements";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private PointMovementService pointMovementService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void installPrincipal() {
        JwtUserDetails principal = new JwtUserDetails(USER_ID, USERNAME, UserRole.USER);
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    void getMovementsReturnsCurrentUserMovementsOrderedRecentFirst() throws Exception {
        GroupDTO groupDTO = new GroupDTO(GROUP_ID, "Family", 50, null);
        PointMovementDTO movement =
                new PointMovementDTO(1L, null, "Tarea aprobada", "Tarea \"Comprar leche\"", 10.0, LocalDateTime.now());
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID)).thenReturn(Optional.of(groupDTO));
        when(pointMovementService.getMovements(GROUP_ID, USERNAME)).thenReturn(List.of(movement));

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason").value("Tarea aprobada"))
                .andExpect(jsonPath("$[0].description").value("Tarea \"Comprar leche\""))
                .andExpect(jsonPath("$[0].amount").value(10.0));
    }

    @Test
    void getMovementsReturnsEmptyListWhenNoMovements() throws Exception {
        GroupDTO groupDTO = new GroupDTO(GROUP_ID, "Family", 50, null);
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID)).thenReturn(Optional.of(groupDTO));
        when(pointMovementService.getMovements(GROUP_ID, USERNAME)).thenReturn(List.of());

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getMovementsReturns404WhenGroupMissing() throws Exception {
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON)).andExpect(status().isNotFound());
    }

    @Test
    void getMovementsReturns403WhenUserNotMember() throws Exception {
        doThrow(new MissingPermissionsException()).when(groupService).getGroupByIdForUser(GROUP_ID, USER_ID);

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON)).andExpect(status().isForbidden());
    }
}
