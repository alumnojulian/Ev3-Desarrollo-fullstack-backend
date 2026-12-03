package cl.duoc.levelup;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Documentación OpenAPI / Swagger")
class SwaggerIntegrationTest extends ApiTestBase {

    @Test
    @DisplayName("El documento OpenAPI publica los endpoints CRUD y el esquema de seguridad JWT")
    void openApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Level-Up Gamer API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/productos'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/productos'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/productos/{codigo}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/productos/{codigo}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post").exists());
    }

    @Test
    @DisplayName("Swagger UI está disponible sin iniciar sesión")
    void swaggerUi() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
    }
}
