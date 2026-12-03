package cl.duoc.levelup.dto;

import cl.duoc.levelup.model.DetalleOrden;
import cl.duoc.levelup.model.EstadoOrden;
import cl.duoc.levelup.model.Orden;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** DTOs de órdenes de compra. */
public final class OrdenDtos {

    private OrdenDtos() {
    }

    @Schema(description = "Carrito a pagar. El servidor recalcula precios, descuentos y stock: no confía en los montos del navegador.")
    public record OrdenRequest(
            @NotEmpty(message = "Tu carrito está vacío.")
            @Size(max = 50, message = "Una orden puede tener como máximo 50 productos distintos.")
            List<@Valid ItemRequest> items,

            @Schema(example = "LEVELUP10", description = "Cupón opcional")
            @Pattern(regexp = "^$|^[A-Za-z0-9]{4,15}$", message = "El cupón solo lleva letras y números (entre 4 y 15 caracteres).")
            String cupon) {
    }

    public record ItemRequest(
            @Schema(example = "JM001")
            @NotBlank(message = "Falta el código del producto.")
            String codigo,

            @Schema(example = "2")
            @NotNull(message = "Falta la cantidad.") @Min(value = 1, message = "La cantidad mínima es 1.") @Max(value = 99, message = "La cantidad máxima por producto es 99.")
            Integer cantidad) {
    }

    public record ItemResponse(String codigo, String nombre, BigDecimal precio, int cantidad, BigDecimal subtotal) {
        public static ItemResponse de(DetalleOrden d) {
            return new ItemResponse(d.getCodigoProducto(), d.getNombreProducto(), d.getPrecioUnitario(), d.getCantidad(), d.subtotal());
        }
    }

    @Schema(description = "Orden de compra")
    public record OrdenResponse(
            Long id,
            @Schema(example = "LUG-0001") String numero,
            OffsetDateTime fecha,
            String correo,
            String cliente,
            List<ItemResponse> items,
            BigDecimal subtotal,
            BigDecimal descuento,
            @Schema(example = "Descuento Duoc 20 %") String origenDescuento,
            String cupon,
            BigDecimal total,
            @Schema(example = "Pendiente") String estado,
            @Schema(description = "Estados a los que puede pasar la orden", example = "[\"Pagada\", \"Cancelada\"]") List<String> estadosSiguientes) {

        public static OrdenResponse de(Orden o) {
            return new OrdenResponse(o.getId(), o.getNumero(), Fechas.conZona(o.getFecha()), o.getCorreo(), o.getCliente(),
                    o.getItems().stream().map(ItemResponse::de).toList(),
                    o.getSubtotal(), o.getDescuento(), o.getOrigenDescuento(), o.getCodigoCupon(), o.getTotal(),
                    o.getEstado().getEtiqueta(),
                    o.getEstado().siguientesPermitidos().stream().map(EstadoOrden::getEtiqueta).toList());
        }
    }

    public record CambioEstadoRequest(
            @Schema(example = "Pagada", allowableValues = {"Pendiente", "Pagada", "Enviada", "Entregada", "Cancelada"})
            @NotBlank(message = "Indica el nuevo estado.")
            String estado) {
    }
}
