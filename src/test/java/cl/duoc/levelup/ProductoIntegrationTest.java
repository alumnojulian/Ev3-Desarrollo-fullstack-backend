package cl.duoc.levelup;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("CRUD de productos y restricciones por rol")
class ProductoIntegrationTest extends ApiTestBase {

    private Map<String, Object> dixit() {
        Map<String, Object> p = new HashMap<>();
        p.put("codigo", "JM003");
        p.put("nombre", "Dixit");
        p.put("descripcion", "Cartas ilustradas");
        p.put("precio", 27990);
        p.put("stock", 12);
        p.put("stockCritico", 3);
        p.put("categoria", "Juegos de Mesa");
        p.put("fabricante", "Libellud");
        return p;
    }

    @Test
    @DisplayName("El catálogo es público y trae los 12 productos iniciales con su estado de stock")
    void listarPublico() throws Exception {
        mvc.perform(get(API + "/productos"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG))
                .andExpect(jsonPath("$", hasSize(12)))
                .andExpect(jsonPath("$[?(@.codigo=='CO001')].estadoStock").value(contains("critico")));
        mvc.perform(get(API + "/productos").param("categoria", "Consolas"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Sin token 401, Vendedor 403, Administrador 201")
    void crearSegunRol() throws Exception {
        mvc.perform(post(API + "/productos").contentType(MediaType.APPLICATION_JSON).content(json(dixit())))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(API + "/productos").header(HttpHeaders.AUTHORIZATION, vendedor())
                        .contentType(MediaType.APPLICATION_JSON).content(json(dixit())))
                .andExpect(status().isForbidden());
        mvc.perform(post(API + "/productos").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON).content(json(dixit())))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/api/v1/productos/JM003")))
                .andExpect(jsonPath("$.distribuidor").value("Level-Up Gamer"))
                .andExpect(jsonPath("$.imagen").value("img/productos/catan.svg")); // imagen de la categoría
    }

    @Test
    @DisplayName("Validaciones: campos inválidos (400) y código repetido (409)")
    void validaciones() throws Exception {
        String token = admin();
        Map<String, Object> malo = Map.of("codigo", "X", "nombre", "", "precio", -5, "stock", 1, "categoria", "");
        mvc.perform(post(API + "/productos").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(malo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigo").exists())
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio."))
                .andExpect(jsonPath("$.errores.precio").value("El precio no puede ser menor que 0."));
        Map<String, Object> repetido = dixit();
        repetido.put("codigo", "jm001");
        mvc.perform(post(API + "/productos").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(repetido)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.codigo").value("Ya existe un producto con ese código."));
    }

    @Test
    @DisplayName("Actualizar y eliminar (Administrador)")
    void actualizarYEliminar() throws Exception {
        String token = admin();
        Map<String, Object> cambios = dixit();
        cambios.put("nombre", "Catan Edición 2026");
        cambios.put("stock", 2);
        mvc.perform(put(API + "/productos/JM001").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(cambios)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("JM001"))
                .andExpect(jsonPath("$.nombre").value("Catan Edición 2026"))
                .andExpect(jsonPath("$.estadoStock").value("critico"));
        mvc.perform(delete(API + "/productos/JM001").header(HttpHeaders.AUTHORIZATION, vendedor()))
                .andExpect(status().isForbidden());
        mvc.perform(delete(API + "/productos/JM001").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
        mvc.perform(get(API + "/productos/JM001")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Imagen subida: se guarda aparte y se sirve con su tipo y caché")
    void imagenSubida() throws Exception {
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");
        Map<String, Object> conImagen = dixit();
        conImagen.put("imagen", "data:image/png;base64," + Base64.getEncoder().encodeToString(png));
        MvcResult r = mvc.perform(post(API + "/productos").header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON).content(json(conImagen)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imagen", containsString("/api/v1/productos/JM003/imagen?v=")))
                .andReturn();
        assertThat(leer(r).get("imagen").asText()).startsWith("http");
        MvcResult img = mvc.perform(get(API + "/productos/JM003/imagen"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("max-age=86400")))
                .andReturn();
        assertThat(img.getResponse().getContentAsByteArray()).isEqualTo(png);
    }

    @Test
    @DisplayName("Categorías: listado público y no se elimina una con productos (422)")
    void categorias() throws Exception {
        mvc.perform(get(API + "/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].cantidadProductos").value(2));
        mvc.perform(delete(API + "/categorias/1").header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isUnprocessableEntity());
    }
}
