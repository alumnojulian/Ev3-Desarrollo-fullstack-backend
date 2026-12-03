package cl.duoc.levelup.dto;

import cl.duoc.levelup.model.Cupon;
import cl.duoc.levelup.model.TipoCupon;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** DTOs de cupones de descuento. */
public final class CuponDtos {

    private CuponDtos() {
    }

    @Schema(description = "Datos de un cupón")
    public record CuponRequest(
            @Schema(example = "CYBER15")
            @NotBlank(message = "El código del cupón es obligatorio.")
            @Pattern(regexp = "^[A-Za-z0-9]{4,15}$", message = "El cupón solo lleva letras y números (entre 4 y 15 caracteres).")
            String codigo,

            @Schema(example = "PORCENTAJE")
            @NotNull(message = "Indica el tipo de cupón (PORCENTAJE o MONTO).")
            TipoCupon tipo,

            @Schema(example = "15")
            @NotNull(message = "El valor es obligatorio.") @DecimalMin(value = "0.01", message = "El valor debe ser mayor que 0.")
            BigDecimal valor,

            @Schema(example = "30000", description = "Compra mínima (opcional)")
            @DecimalMin(value = "0", message = "La compra mínima no puede ser negativa.")
            BigDecimal minimo,

            @Schema(example = "15 % de descuento en el Cyber")
            @NotBlank(message = "La descripción es obligatoria.") @Size(max = 150)
            String descripcion,

            @Schema(example = "true")
            Boolean activo) {
    }

    public record CuponResponse(String codigo, TipoCupon tipo, BigDecimal valor, BigDecimal minimo, String descripcion, boolean activo) {
        public static CuponResponse de(Cupon c) {
            return new CuponResponse(c.getCodigo(), c.getTipo(), c.getValor(), c.getMinimo(), c.getDescripcion(), c.isActivo());
        }
    }
}
