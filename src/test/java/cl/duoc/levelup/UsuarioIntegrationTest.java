package cl.duoc.levelup;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Mantenedor de usuarios (solo Administrador) y reglas de negocio")
class UsuarioIntegrationTest extends ApiTestBase {

    private Map<String, Object> vendedora() {
        Map<String, Object> u = new HashMap<>();
        u.put("run", "187654327");
        u.put("nombre", "Valentina");
        u.put("apellidos", "Muñoz");
        u.put("correo", "valentina@gmail.com");
        u.put("password", "clave1");
        u.put("tipo", "Vendedor");
        u.put("region", "Región Metropolitana de Santiago");
        u.put("comuna", "Puente Alto");
        u.put("direccion", "Av. Concha y Toro 1820");
        return u;
    }

    @Test
    @DisplayName("Vendedor y Cliente no acceden (403); Administrador lista los 4 usuarios")
    void accesoPorRol() throws Exception {
        mvc.perform(get(API + "/usuarios").header(HttpHeaders.AUTHORIZATION, vendedor())).andExpect(status().isForbidden());
        mvc.perform(get(API + "/usuarios").header(HttpHeaders.AUTHORIZATION, cliente())).andExpect(status().isForbidden());
        mvc.perform(get(API + "/usuarios").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    @DisplayName("Crear, editar y eliminar un usuario; correo repetido 409")
    void crud() throws Exception {
        String token = admin();
        mvc.perform(post(API + "/usuarios").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(vendedora())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("Vendedor"))
                .andExpect(jsonPath("$.descuentoDuoc").value(false));

        Map<String, Object> repetido = vendedora();
        repetido.put("run", "201234565");
        mvc.perform(post(API + "/usuarios").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(repetido)))
                .andExpect(status().isConflict());

        Map<String, Object> cambios = vendedora();
        cambios.put("correo", "valentina@duoc.cl");
        cambios.put("password", "");
        mvc.perform(put(API + "/usuarios/187654327").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(cambios)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("valentina@duoc.cl"))
                .andExpect(jsonPath("$.descuentoDuoc").value(true));

        mvc.perform(delete(API + "/usuarios/187654327").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
        mvc.perform(get(API + "/usuarios/187654327").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("No se puede eliminar la propia cuenta ni dejar el sistema sin Administrador")
    void reglasDeAdministrador() throws Exception {
        String token = admin();
        mvc.perform(delete(API + "/usuarios/111111111").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje").value("No puedes eliminar tu propia cuenta mientras tienes la sesión abierta."));

        Map<String, Object> degradar = vendedora();
        degradar.put("run", "111111111");
        degradar.put("correo", "admin@duoc.cl");
        degradar.put("password", "");
        mvc.perform(put(API + "/usuarios/111111111").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(degradar)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errores.tipo").value("Debe existir al menos un Administrador."));
    }
}
