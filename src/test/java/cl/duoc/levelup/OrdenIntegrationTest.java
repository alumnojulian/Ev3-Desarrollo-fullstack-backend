package cl.duoc.levelup;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Compras: precios del servidor, descuentos, stock y flujo de estados")
class OrdenIntegrationTest extends ApiTestBase {

    private MvcResult comprar(String token, String codigo, int cantidad, String cupon) throws Exception {
        Map<String, Object> body = cupon == null
                ? Map.of("items", List.of(Map.of("codigo", codigo, "cantidad", cantidad)))
                : Map.of("items", List.of(Map.of("codigo", codigo, "cantidad", cantidad)), "cupon", cupon);
        return mvc.perform(post(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content(json(body))).andReturn();
    }

    @Test
    @DisplayName("Alumno Duoc: se aplica el 20 % (mayor que el cupón) y se descuenta el stock")
    void compraDuoc() throws Exception {
        MvcResult r = comprar(alumnoDuoc(), "JM001", 2, "LEVELUP10");
        mvc.perform(get(API + "/productos/JM001")).andExpect(jsonPath("$.stock").value(23));
        org.assertj.core.api.Assertions.assertThat(r.getResponse().getStatus()).isEqualTo(201);
        var orden = leer(r);
        org.assertj.core.api.Assertions.assertThat(orden.get("numero").asText()).matches("LUG-\\d{4}");
        org.assertj.core.api.Assertions.assertThat(orden.get("subtotal").decimalValue()).isEqualByComparingTo("59980");
        org.assertj.core.api.Assertions.assertThat(orden.get("descuento").decimalValue()).isEqualByComparingTo("11996");
        org.assertj.core.api.Assertions.assertThat(orden.get("total").decimalValue()).isEqualByComparingTo("47984");
        org.assertj.core.api.Assertions.assertThat(orden.get("origenDescuento").asText()).isEqualTo("Descuento Duoc 20 %");
        org.assertj.core.api.Assertions.assertThat(orden.get("estado").asText()).isEqualTo("Pendiente");
    }

    @Test
    @DisplayName("Cliente sin correo Duoc: se aplica el cupón LEVELUP10 (10 %)")
    void compraConCupon() throws Exception {
        MvcResult r = comprar(cliente(), "MS001", 1, "levelup10");
        var orden = leer(r);
        org.assertj.core.api.Assertions.assertThat(orden.get("descuento").decimalValue()).isEqualByComparingTo("4999");
        org.assertj.core.api.Assertions.assertThat(orden.get("origenDescuento").asText()).isEqualTo("Cupón LEVELUP10");
    }

    @Test
    @DisplayName("Reglas: stock insuficiente (422), cupón bajo el mínimo (400), carrito vacío (400), sin sesión (401)")
    void reglasDeCompra() throws Exception {
        String token = cliente();
        mvc.perform(post(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", List.of(Map.of("codigo", "CO001", "cantidad", 5))))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje", containsString("quedan 4 unidades")));
        mvc.perform(post(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", List.of(Map.of("codigo", "PP001", "cantidad", 1)), "cupon", "GAMER5000"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.cupon", containsString("$50.000")));
        mvc.perform(post(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", List.of()))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(API + "/ordenes").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("items", List.of(Map.of("codigo", "JM001", "cantidad", 1))))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Privacidad: el cliente ve solo sus pedidos y no puede listar todas las órdenes")
    void privacidad() throws Exception {
        String duoc = alumnoDuoc();
        long idAjena = leer(comprar(duoc, "JM002", 1, null)).get("id").asLong();
        String cli = cliente();
        comprar(cli, "MP001", 1, null);
        mvc.perform(get(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, cli)).andExpect(status().isForbidden());
        mvc.perform(get(API + "/ordenes/mias").header(HttpHeaders.AUTHORIZATION, cli))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].correo").value("cliente@gmail.com"));
        mvc.perform(get(API + "/ordenes/" + idAjena).header(HttpHeaders.AUTHORIZATION, cli))
                .andExpect(status().isForbidden());
        mvc.perform(get(API + "/ordenes").header(HttpHeaders.AUTHORIZATION, vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("Estados: cancelar repone stock, transición inválida 422, solo Admin elimina órdenes cerradas")
    void flujoDeEstados() throws Exception {
        long id = leer(comprar(cliente(), "SG001", 3, null)).get("id").asLong();
        mvc.perform(get(API + "/productos/SG001")).andExpect(jsonPath("$.stock").value(6));
        String vend = vendedor();
        mvc.perform(patch(API + "/ordenes/" + id + "/estado").header(HttpHeaders.AUTHORIZATION, vend)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"Cancelada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"))
                .andExpect(jsonPath("$.estadosSiguientes", empty()));
        mvc.perform(get(API + "/productos/SG001")).andExpect(jsonPath("$.stock").value(9));
        mvc.perform(patch(API + "/ordenes/" + id + "/estado").header(HttpHeaders.AUTHORIZATION, vend)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"Pagada\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(delete(API + "/ordenes/" + id).header(HttpHeaders.AUTHORIZATION, vend))
                .andExpect(status().isForbidden());
        mvc.perform(delete(API + "/ordenes/" + id).header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isNoContent());
    }
}
