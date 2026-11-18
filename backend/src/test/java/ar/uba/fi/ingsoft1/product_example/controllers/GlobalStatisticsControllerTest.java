package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.GlobalStatisticsService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GlobalStatisticsControllerTest
 * SCRUM-135: Estadisticas Globales
 * SCRUM-156: Flujos de puntos
 */
@WebMvcTest(controllers = GlobalStatisticsController.class)
@Import({SecurityConfig.class, JwtService.class})
class GlobalStatisticsControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GlobalStatisticsService globalStatisticsService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = "superadmin", roles = "SUPERADMIN")
    void superadminCanViewAggregatedStatisticsOnly() throws Exception {
        when(globalStatisticsService.getGlobalStatistics())
                .thenReturn(new GlobalStatisticsDTO(12, 2, 5, 1, 145.5, 300.0, 120.0, 180.0));

        mockMvc.perform(get("/admin/statistics"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.totalUsers").value(12),
                        jsonPath("$.suspendedUsers").value(2),
                        jsonPath("$.activeGroups").value(5),
                        jsonPath("$.dissolvedGroups").value(1),
                        jsonPath("$.pointsInCirculation").value(145.5),
                        jsonPath("$.positivePointsFlow").value(300.0),
                        jsonPath("$.negativePointsFlow").value(120.0),
                        jsonPath("$.netPointsFlow").value(180.0),
                        jsonPath("$.users").doesNotExist(),
                        jsonPath("$.tasks").doesNotExist(),
                        jsonPath("$.balances").doesNotExist());
    }

    @Test
    @WithMockUser(username = "regular_user")
    void regularUserCannotViewStatistics() throws Exception {
        mockMvc.perform(get("/admin/statistics"))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$.type").value("urn:product-example:problem:missing-permissions"));

        verify(globalStatisticsService, never()).getGlobalStatistics();
    }
}
