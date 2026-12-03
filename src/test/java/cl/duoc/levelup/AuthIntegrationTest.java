package cl.duoc.levelup;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Autenticación JWT: login, roles, refresh con rotación y registro")
class AuthIntegrationTest extends ApiTestBase {

    private MvcResult login(String correo, String clave) throws Exception {
        return mvc.perform(post(API + "/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("correo", correo, "password", clave))))
                .andReturn();
    }

    @Test
    @DisplayName("Login correcto entrega access token y refresh token en cookie HttpOnly")
    void loginCorrecto() throws Exception {
        MvcResult r = login("admin@duoc.cl", "admin123");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(r).get("accessToken").asText()).matches("^[\\w-]+\\.[\\w-]+\\.[\\w-]+$"); // formato JWT
        assertThat(leer(r).get("usuario").get("tipo").asText()).isEqualTo("Administrador");
        assertThat(leer(r).has("refreshToken")).isFalse(); // nunca en el cuerpo
        String cookie = r.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(cookie).contains("lug_refresh=", "HttpOnly", "SameSite=Strict", "Path=/api/v1/auth");
    }

    @Test
    @DisplayName("Clave incorrecta responde 401 con mensaje genérico (no revela si el correo existe)")
    void loginIncorrecto() throws Exception {
        mvc.perform(post(API + "/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("correo", "admin@duoc.cl", "password", "mala"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos."));
        mvc.perform(post(API + "/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("correo", "noexiste@gmail.com", "password", "mala"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos."));
    }

    @Test
    @DisplayName("Tras 5 intentos fallidos el correo se bloquea (429)")
    void bloqueoPorFuerzaBruta() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(login("atacado@gmail.com", "x" + i).getResponse().getStatus()).isEqualTo(401);
        }
        assertThat(login("atacado@gmail.com", "otra").getResponse().getStatus()).isEqualTo(429);
    }

    @Test
    @DisplayName("Recursos protegidos: sin token 401, token alterado 401, token válido 200")
    void recursosProtegidos() throws Exception {
        mvc.perform(get(API + "/auth/me")).andExpect(status().isUnauthorized());
        String token = admin();
        String alterado = token.substring(0, token.length() - 3) + "abc";
        mvc.perform(get(API + "/auth/me").header(HttpHeaders.AUTHORIZATION, alterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("El token de acceso no es válido."));
        mvc.perform(get(API + "/auth/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("admin@duoc.cl"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("Refresh rota el token: entrega un access token nuevo y una cookie distinta")
    void refreshRota() throws Exception {
        Cookie original = login("cliente@gmail.com", "cliente1").getResponse().getCookie("lug_refresh");
        MvcResult r = mvc.perform(post(API + "/auth/refresh").cookie(original))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(emptyString())))
                .andReturn();
        Cookie nueva = r.getResponse().getCookie("lug_refresh");
        assertThat(nueva).isNotNull();
        assertThat(nueva.getValue()).isNotEqualTo(original.getValue());
        assertThat(nueva.isHttpOnly()).isTrue();
    }

    @Test
    @DisplayName("Un refresh token revocado no sirve: 401 y la cookie se borra")
    void refreshRevocado() throws Exception {
        Cookie cookie = login("cliente@gmail.com", "cliente1").getResponse().getCookie("lug_refresh");
        mvc.perform(post(API + "/auth/logout").cookie(cookie)).andExpect(status().isNoContent());
        mvc.perform(post(API + "/auth/refresh").cookie(cookie))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
    }

    @Test
    @DisplayName("Refresh sin cookie responde 401")
    void refreshSinCookie() throws Exception {
        mvc.perform(post(API + "/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Registro: crea Cliente, aplica descuento Duoc y suma 100 puntos al referente")
    void registroConReferido() throws Exception {
        Map<String, Object> datos = Map.of("run", "187654327", "nombre", "Javiera", "apellidos", "Rojas Soto",
                "correo", "javiera@duoc.cl", "password", "clave123", "fechaNacimiento", "2001-04-20",
                "region", "Región Metropolitana de Santiago", "comuna", "San Bernardo", "direccion", "Freire 857",
                "referido", "lupcamil");
        mvc.perform(post(API + "/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json(datos)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.tipo").value("Cliente"))
                .andExpect(jsonPath("$.usuario.descuentoDuoc").value(true))
                .andExpect(jsonPath("$.usuario.codigoReferido", startsWith("LUP")))
                .andExpect(jsonPath("$.mensajeReferido", containsString("100 puntos")));
        mvc.perform(get(API + "/auth/me").header(HttpHeaders.AUTHORIZATION, cliente()))
                .andExpect(jsonPath("$.puntos").value(100));
        // la cuenta nueva ya puede iniciar sesión
        assertThat(login("javiera@duoc.cl", "clave123").getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Registro rechaza menores de 18, RUN inválido, dominios no permitidos y RUN repetido")
    void registroInvalido() throws Exception {
        Map<String, Object> menor = Map.of("run", "187654327", "nombre", "Ana", "apellidos", "Pérez", "correo", "ana@gmail.com",
                "password", "clave1", "fechaNacimiento", "2015-01-01", "region", "R", "comuna", "C", "direccion", "D");
        mvc.perform(post(API + "/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json(menor)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fechaNacimiento").value("Debes tener al menos 18 años para registrarte."));

        Map<String, Object> malo = Map.of("run", "19011022K", "nombre", "Ana", "apellidos", "Pérez", "correo", "ana@hotmail.com",
                "password", "clave1", "fechaNacimiento", "2000-01-01", "region", "R", "comuna", "C", "direccion", "D");
        mvc.perform(post(API + "/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json(malo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.run").exists())
                .andExpect(jsonPath("$.errores.correo").exists());

        Map<String, Object> repetido = Map.of("run", "123456785", "nombre", "Ana", "apellidos", "Pérez", "correo", "otra@gmail.com",
                "password", "clave1", "fechaNacimiento", "2000-01-01", "region", "R", "comuna", "C", "direccion", "D");
        mvc.perform(post(API + "/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json(repetido)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.run").value("Ya existe un usuario con ese RUN."));
    }
}
