package ar.uba.fi.ingsoft1.product_example.brands;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = BrandRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class BrandRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BrandService brandService;

    @Test
    @WithMockUser
    void getBrandsReturnsAllBrands() throws Exception {
        var dto = new BrandDTO(1L, "Name");
        when(brandService.getBrands()).thenReturn(List.of(dto));

        var request = get("/brands").contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isOk(),
                jsonPath("$[0].id").value(1),
                jsonPath("$[0].name").value("Name")
        );
    }

    @Test
    @WithMockUser
    void getExistingBrandById() throws Exception {
        final long id = 1;
        final String name = "Name";

        var dto = new BrandDTO(id, name);
        when(brandService.getBrandById(id)).thenReturn(Optional.of(dto));

        var request = get("/brands/" + id).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isOk(),
                jsonPath("$.id").value(id),
                jsonPath("$.name").value(name)
        );
    }

    @Test
    @WithMockUser
    void getAbsentBrandById() throws Exception {
        final long id = 1;

        when(brandService.getBrandById(id)).thenReturn(Optional.empty());

        var request = get("/brands/" + id).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isNotFound()
        );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createBrandSuccessfully() throws Exception {
        var resultBrand = new BrandDTO(1L, "Name");
        when(brandService.createBrand(new BrandCreateDTO("Name"))).thenReturn(resultBrand);

        var request = post("/brands")
                .content("{\"name\":\"Name\"}")
                .contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isCreated(),
                jsonPath("$.id").value(resultBrand.id()),
                jsonPath("$.name").value(resultBrand.name())
        );
    }

    @Test
    @WithMockUser
    void createBrandWithRegularUser() throws Exception {
        // Igual que con products: crear un brand requiere rol ADMIN (ver SecurityConfig,
        // regla `.requestMatchers(HttpMethod.POST, "/brands").hasRole(...)`). Un usuario
        // sin ese rol tiene que recibir 403 antes de que el request llegue al service.
        var request = post("/brands")
                .content("{\"name\":\"Name\"}")
                .contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isForbidden()
        );
    }

    @Test
    @WithMockUser(roles = {UserRole.Fields.ADMIN})
    void createBrandWithMalformedJson() throws Exception {
        var request = post("/brands")
                .content("{")
                .contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isBadRequest()
        );
    }
}
