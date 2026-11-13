package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import ar.uba.fi.ingsoft1.product_example.services.PointBalanceService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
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

@WebMvcTest(controllers = PointBalanceRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class PointBalanceRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final Long USER_ID = 1L;
    private static final String URL = "/groups/1/balance";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PointBalanceService pointBalanceService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void installPrincipal() {
        JwtUserDetails principal = new JwtUserDetails(USER_ID, "member", UserRole.USER);
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    void getBalanceReturnsUpcomingExpirations() throws Exception {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 12, 31, 0, 0);
        when(pointBalanceService.getBalance(GROUP_ID, USER_ID))
                .thenReturn(new PointBalanceDTO(
                        30.0, 10.0, expiresAt, 10.0, List.of(new PointExpirationDTO(expiresAt, 10.0))));

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupBalance").value(30.0))
                .andExpect(jsonPath("$.expiringSoonPoints").value(10.0))
                .andExpect(jsonPath("$.nextExpirationDate").exists())
                .andExpect(jsonPath("$.upcomingExpirations[0].amount").value(10.0));
    }

    @Test
    void getBalanceReturns404WhenGroupMissing() throws Exception {
        when(pointBalanceService.getBalance(GROUP_ID, USER_ID)).thenThrow(new GroupNotFoundException(GROUP_ID));

        mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON)).andExpect(status().isNotFound());
    }
}
