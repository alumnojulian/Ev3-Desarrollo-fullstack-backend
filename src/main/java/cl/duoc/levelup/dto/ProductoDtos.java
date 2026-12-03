package cl.duoc.levelup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** DTOs de productos y categorías. */
public final class ProductoDtos {

    private ProductoDtos() {
    }

    @Schema(description = "Datos para crear o editar un producto")
    public record ProductoRequest(
            @Schema(example = "JM003", description = "Obligatorio al crear (mínimo 3 caracteres). En la edición se ignora.")
            @Size(min = 3, max = 20, message = "El código debe tener entre 3 y 20 caracteres.")
            @Pattern(regexp = "^[A-Za-z0-9-]*$", message = "El código solo lleva letras, números y guiones.")
            String codigo,

            @Schema(example = "Dixit")
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
            String nombre,

            @Schema(example = "Juego de cartas ilustradas para toda la familia.")
            @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
            String descripcion,

            @Schema(example = "27990")
            @NotNull(message = "El precio es obligatorio.") @DecimalMin(value = "0", message = "El precio no puede ser menor que 0.")
            @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 2 decimales.")
            BigDecimal precio,

            @Schema(example = "12")
            @NotNull(message = "El stock es obligatorio.") @Min(value = 0, message = "El stock no puede ser menor que 0.")
            Integer stock,

            @Schema(example = "3", description = "Opcional. Si el stock queda igual o menor, el producto se marca como crítico.")
            @Min(value = 0, message = "El stock crítico no puede ser menor que 0.")
            Integer stockCritico,

            @Schema(example = "Juegos de Mesa")
            @NotBlank(message = "Selecciona una categoría.")
            String categoria,

            @Schema(example = "Libellud")
            @Size(max = 100, message = "El fabricante no puede superar los 100 caracteres.")
            String fabricante,

            @Schema(example = "Level-Up Gamer")
            @Size(max = 100, message = "El distribuidor no puede superar los 100 caracteres.")
            String distribuidor,

            @Schema(description = "Opcional. Imagen como data URL (data:image/png;base64,...) de hasta 300 KB, o ruta estática img/productos/... "
                    + "Si no se envía: al crear se usa la imagen de la categoría y al editar se mantiene la actual.")
            @Size(max = 420_000, message = "La imagen no puede superar los 300 KB.")
            String imagen) {
    }

    @Schema(description = "Producto del catálogo")
    public record ProductoResponse(
            @Schema(example = "JM001") String codigo,
            @Schema(example = "Catan") String nombre,
            String descripcion,
            @Schema(example = "29990") BigDecimal precio,
            @Schema(example = "25") int stock,
            @Schema(example = "5") Integer stockCritico,
            @Schema(example = "Juegos de Mesa") String categoria,
            Long categoriaId,
            String fabricante,
            String distribuidor,
            @Schema(description = "Ruta estática del frontend o URL de la imagen subida", example = "img/productos/catan.svg") String imagen,
            @Schema(description = "ok | critico | agotado", example = "ok") String estadoStock) {
    }

    @Schema(description = "Datos de una categoría")
    public record CategoriaRequest(
            @Schema(example = "Realidad Virtual")
            @NotBlank(message = "El nombre de la categoría es obligatorio.") @Size(max = 60, message = "El nombre no puede superar los 60 caracteres.")
            String nombre,

            @Schema(example = "img/productos/controlador.svg", description = "Imagen que usan los productos de la categoría sin imagen propia")
            @Size(max = 200)
            String imagenPorDefecto) {
    }

    public record CategoriaResponse(Long id, String nombre, String imagenPorDefecto, long cantidadProductos) {
    }
}
