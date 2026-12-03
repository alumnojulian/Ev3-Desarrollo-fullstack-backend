package cl.duoc.levelup.service;

import cl.duoc.levelup.model.Cupon;
import cl.duoc.levelup.model.TipoCupon;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Regla de descuentos de Level-Up Gamer (la misma del frontend, pero aquí es la que vale):
 *  - Correos Duoc: 20 % de por vida.
 *  - Cupón: porcentaje o monto fijo, con compra mínima opcional.
 *  - NO son acumulables: se aplica el mayor de los dos.
 */
@Component
public class CalculadoraDescuentos {

    public static final BigDecimal TASA_DUOC = new BigDecimal("0.20");
    public static final String ORIGEN_DUOC = "Descuento Duoc 20 %";

    public record Resultado(BigDecimal descuento, String origen) {
        public static Resultado ninguno() {
            return new Resultado(BigDecimal.ZERO, null);
        }
    }

    public Resultado calcular(BigDecimal subtotal, boolean clienteDuoc, Cupon cupon) {
        BigDecimal porDuoc = clienteDuoc ? redondear(subtotal.multiply(TASA_DUOC)) : BigDecimal.ZERO;
        BigDecimal porCupon = descuentoDeCupon(subtotal, cupon);

        if (porDuoc.signum() > 0 && porDuoc.compareTo(porCupon) >= 0) {
            return new Resultado(porDuoc, ORIGEN_DUOC);
        }
        if (porCupon.signum() > 0) {
            return new Resultado(porCupon, "Cupón " + cupon.getCodigo());
        }
        return Resultado.ninguno();
    }

    public BigDecimal descuentoDeCupon(BigDecimal subtotal, Cupon cupon) {
        if (cupon == null || !cupon.isActivo() || !cumpleMinimo(cupon, subtotal)) return BigDecimal.ZERO;
        if (cupon.getTipo() == TipoCupon.PORCENTAJE) {
            return redondear(subtotal.multiply(cupon.getValor()).divide(BigDecimal.valueOf(100)));
        }
        return cupon.getValor().min(subtotal);
    }

    public boolean cumpleMinimo(Cupon cupon, BigDecimal subtotal) {
        return cupon.getMinimo() == null || subtotal.compareTo(cupon.getMinimo()) >= 0;
    }

    /** Pesos chilenos sin decimales, redondeando la mitad hacia arriba (igual que Math.round en el frontend). */
    private static BigDecimal redondear(BigDecimal valor) {
        return valor.setScale(0, RoundingMode.HALF_UP);
    }
}
