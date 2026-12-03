package cl.duoc.levelup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base de las pruebas de integración: levanta la aplicación completa (seguridad, JPA, H2 con los datos
 * iniciales) y la prueba por HTTP con MockMvc. Cada prueba corre en una transacción que se revierte al final.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class ApiTestBase {

    public static final String API = "/api/v1";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper mapper;

    protected String json(Object o) throws Exception {
        return mapper.writeValueAsString(o);
    }

    protected JsonNode leer(MvcResult r) throws Exception {
        return mapper.readTree(r.getResponse().getContentAsString());
    }

    /** Inicia sesión y devuelve "Bearer <accessToken>" listo para la cabecera Authorization. */
    protected String bearer(String correo, String clave) throws Exception {
        MvcResult r = mvc.perform(post(API + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + clave + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + leer(r).get("accessToken").asText();
    }

    protected String admin() throws Exception {
        return bearer("admin@duoc.cl", "admin123");
    }

    protected String vendedor() throws Exception {
        return bearer("vendedor@duoc.cl", "vend123");
    }

    protected String cliente() throws Exception {
        return bearer("cliente@gmail.com", "cliente1");
    }

    protected String alumnoDuoc() throws Exception {
        return bearer("alumno@duoc.cl", "duoc1234");
    }
}
