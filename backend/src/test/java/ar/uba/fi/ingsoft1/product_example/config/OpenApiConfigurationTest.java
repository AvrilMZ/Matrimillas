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
                        jsonPath("$.info.title").value("Matrimillas Backend"),
                        jsonPath("$.components.securitySchemes['BearerAuthentication']")
                                .exists());
    }

    @Test
    void polymorphicSchemasUseOneOfWithoutInheritanceAllOf() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.components.schemas.BonusRuleDTO.oneOf.length()")
                                .value(4),
                        jsonPath("$.components.schemas.BonusRuleDTO.discriminator.mapping.weekend")
                                .value("#/components/schemas/WeekendRuleDTO"),
                        jsonPath("$.components.schemas.BonusRuleDTO.properties").doesNotExist(),
                        jsonPath("$.components.schemas.BirthdayRuleDTO.allOf").doesNotExist(),
                        jsonPath("$.components.schemas.ComboRuleDTO.allOf").doesNotExist(),
                        jsonPath("$.components.schemas.DateRuleDTO.allOf").doesNotExist(),
                        jsonPath("$.components.schemas.WeekendRuleDTO.allOf").doesNotExist(),
                        jsonPath("$.components.schemas.CreateBonusRuleRequest.oneOf.length()")
                                .value(4),
                        jsonPath("$.components.schemas.CreateBonusRuleRequest.discriminator.mapping.weekend")
                                .value("#/components/schemas/CreateWeekendRuleDTO"),
                        jsonPath("$.components.schemas.CreateBonusRuleRequest.properties")
                                .doesNotExist(),
                        jsonPath("$.components.schemas.CreateBirthdayRuleDTO.allOf")
                                .doesNotExist(),
                        jsonPath("$.components.schemas.CreateComboRuleDTO.allOf")
                                .doesNotExist(),
                        jsonPath("$.components.schemas.CreateDateRuleDTO.allOf").doesNotExist(),
                        jsonPath("$.components.schemas.CreateWeekendRuleDTO.allOf")
                                .doesNotExist());
    }
}
