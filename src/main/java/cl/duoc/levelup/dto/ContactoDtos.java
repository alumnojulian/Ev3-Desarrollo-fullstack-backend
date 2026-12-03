package cl.duoc.levelup.dto;

import cl.duoc.levelup.model.MensajeContacto;
import cl.duoc.levelup.model.SuscripcionNewsletter;
import cl.duoc.levelup.validation.CorreoPermitido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/** DTOs de contacto, newsletter y respuestas simples. */
public final class ContactoDtos {

    private ContactoDtos() {
    }

    public record MensajeRequest(
            @Schema(example = "Camila Cliente Demo")
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
            String nombre,

            @Schema(example = "cliente@gmail.com")
            @NotBlank(message = "El correo es obligatorio.") @Email(message = "Escribe un correo con formato válido.")
            @Size(max = 100) @CorreoPermitido
            String correo,

            @Schema(example = "¿Tienen stock de la PS5 para la próxima semana?")
            @NotBlank(message = "El comentario es obligatorio.") @Size(max = 500, message = "El comentario no puede superar los 500 caracteres.")
            String comentario) {
    }

    public record MensajeResponse(Long id, String nombre, String correo, String comentario, OffsetDateTime fecha, boolean leido) {
        public static MensajeResponse de(MensajeContacto m) {
            return new MensajeResponse(m.getId(), m.getNombre(), m.getCorreo(), m.getComentario(), Fechas.conZona(m.getFecha()), m.isLeido());
        }
    }

    public record NewsletterRequest(
            @Schema(example = "tucorreo@gmail.com")
            @NotBlank(message = "El correo es obligatorio.") @Email(message = "Escribe un correo con formato válido.")
            @Size(max = 100) @CorreoPermitido
            String correo) {
    }

    public record SuscripcionResponse(Long id, String correo, OffsetDateTime fecha) {
        public static SuscripcionResponse de(SuscripcionNewsletter s) {
            return new SuscripcionResponse(s.getId(), s.getCorreo(), Fechas.conZona(s.getFecha()));
        }
    }

    @Schema(description = "Respuesta con un mensaje para mostrar al usuario")
    public record MensajeSimple(String mensaje) {
    }

    @Schema(description = "Indicadores del panel de administración")
    public record ResumenResponse(
            long productos,
            long productosCriticos,
            long ordenes,
            java.math.BigDecimal ventasTotales,
            @Schema(description = "Solo para Administrador") Long usuarios,
            @Schema(description = "Solo para Administrador") Long mensajesSinLeer) {
    }
}
