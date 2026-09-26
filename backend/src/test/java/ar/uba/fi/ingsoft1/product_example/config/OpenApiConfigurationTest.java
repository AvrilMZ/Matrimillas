package ar.uba.fi.ingsoft1.product_example.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsAreServedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.info.title").value("Simple Product App Backend"),
                        jsonPath("$.paths['/brands']").exists(),
                        jsonPath("$.paths['/products']").exists(),
                        jsonPath("$.components.securitySchemes['Bearer Authentication']")
                                .exists());
    }
}
