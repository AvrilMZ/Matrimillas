package ar.uba.fi.ingsoft1.product_example.brands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

// @Transactional hace rollback automático al final de cada test, así ninguno deja
// datos que puedan afectar a los demás.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BrandIntegrationTest {

    @Autowired
    private BrandService brandService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "user")
    void getAllReturnsCreatedBrand() throws Exception {
        // Test de punta a punta: creamos el brand a través del service real (nada
        // mockeado) y verificamos que el endpoint HTTP devuelva ese dato real.
        brandService.createBrand(new BrandCreateDTO("Adidas"));

        var request = get("/brands").contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[0].id").isNumber(),
                        jsonPath("$[0].name").value("Adidas"));
    }

    @Test
    void getByIdReturnsCreatedBrand() {
        var created = brandService.createBrand(new BrandCreateDTO("Puma"));

        var response = brandService.getBrandById(created.id());

        assertEquals("Puma", response.orElseThrow().name());
    }
}
