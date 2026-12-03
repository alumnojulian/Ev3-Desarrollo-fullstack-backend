package cl.duoc.levelup;

import cl.duoc.levelup.model.Cupon;
import cl.duoc.levelup.model.EstadoOrden;
import cl.duoc.levelup.model.TipoCupon;
import cl.duoc.levelup.service.CalculadoraDescuentos;
import cl.duoc.levelup.validation.CorreoPermitidoValidator;
import cl.duoc.levelup.validation.RunValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Pruebas unitarias de reglas de negocio puras (sin Spring ni base de datos). */
@DisplayName("Reglas de negocio unitarias")
class ReglasUnitariasTest {

    private final CalculadoraDescuentos calc = new CalculadoraDescuentos();
    private final Cupon levelup10 = new Cupon("LEVELUP10", TipoCupon.PORCENTAJE, BigDecimal.TEN, null, "10 %");
    private final Cupon gamer5000 = new Cupon("GAMER5000", TipoCupon.MONTO, BigDecimal.valueOf(5000), BigDecimal.valueOf(50000), "$5.000");

    @ParameterizedTest
    @ValueSource(strings = {"123456785", "111111111", "201234565", "187654327"})
    @DisplayName("RUN válidos (módulo 11)")
    void runValidos(String run) {
        assertThat(RunValidator.esValido(run)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"19011022K", "12.345.678-5", "12345", "1234567890", "12345678A"})
    @DisplayName("RUN inválidos")
    void runInvalidos(String run) {
        assertThat(RunValidator.esValido(run)).isFalse();
    }

    @Test
    @DisplayName("Correos Duoc reciben descuento; gmail no")
    void correosDuoc() {
        assertThat(CorreoPermitidoValidator.esCorreoDuoc("alumno@duoc.cl")).isTrue();
        assertThat(CorreoPermitidoValidator.esCorreoDuoc("PROFE@profesor.duoc.cl")).isTrue();
        assertThat(CorreoPermitidoValidator.esCorreoDuoc("cliente@gmail.com")).isFalse();
    }

    @Test
    @DisplayName("Descuentos no acumulables: gana el mayor")
    void descuentos() {
        BigDecimal subtotal = BigDecimal.valueOf(100000);
        assertThat(calc.calcular(subtotal, true, levelup10).descuento()).isEqualByComparingTo("20000");
        assertThat(calc.calcular(subtotal, false, levelup10).descuento()).isEqualByComparingTo("10000");
        assertThat(calc.calcular(subtotal, false, gamer5000).origen()).isEqualTo("Cupón GAMER5000");
        assertThat(calc.calcular(BigDecimal.valueOf(40000), false, gamer5000).descuento()).isEqualByComparingTo("0");
        assertThat(calc.calcular(subtotal, false, null).origen()).isNull();
    }

    @Test
    @DisplayName("Flujo de estados de una orden")
    void estados() {
        assertThat(EstadoOrden.PENDIENTE.puedeCambiarA(EstadoOrden.PAGADA)).isTrue();
        assertThat(EstadoOrden.PAGADA.puedeCambiarA(EstadoOrden.CANCELADA)).isTrue();
        assertThat(EstadoOrden.ENVIADA.puedeCambiarA(EstadoOrden.CANCELADA)).isFalse();
        assertThat(EstadoOrden.ENTREGADA.siguientesPermitidos()).isEmpty();
        assertThat(EstadoOrden.desde("pagada")).contains(EstadoOrden.PAGADA);
    }
}
