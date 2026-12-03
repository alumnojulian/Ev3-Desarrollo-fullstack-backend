package cl.duoc.levelup.dto;

import cl.duoc.levelup.model.Usuario;
import cl.duoc.levelup.validation.CorreoPermitido;
import cl.duoc.levelup.validation.RunValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** DTOs del mantenedor de usuarios (solo Administrador). */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    @Schema(description = "Datos de un usuario creado o editado por el Administrador")
    public record UsuarioRequest(
            @Schema(example = "187654327", description = "Sin puntos ni guion. En la edición se ignora (el RUN no cambia).")
            @NotBlank(message = "El RUN es obligatorio.") @RunValido
            String run,

            @Schema(example = "Valentina")
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
            String nombre,

            @Schema(example = "Muñoz Pérez")
            @NotBlank(message = "Los apellidos son obligatorios.") @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
            String apellidos,

            @Schema(example = "valentina@gmail.com")
            @NotBlank(message = "El correo es obligatorio.") @Email(message = "Escribe un correo con formato válido.")
            @Size(max = 100, message = "El correo no puede superar los 100 caracteres.") @CorreoPermitido
            String correo,

            @Schema(example = "clave123", description = "Obligatoria al crear. Al editar, si viene vacía se mantiene la actual.")
            @Pattern(regexp = "^$|^.{4,10}$", message = "La contraseña debe tener entre 4 y 10 caracteres.")
            String password,

            @Schema(example = "1998-09-15")
            @Past(message = "La fecha de nacimiento debe estar en el pasado.")
            LocalDate fechaNacimiento,

            @Schema(example = "+56 9 8765 4321")
            @Pattern(regexp = "^$|^(\\+?56)?[ -]?9([ -]?\\d){8}$", message = "Ingresa un móvil chileno, por ejemplo +56 9 1234 5678.")
            String telefono,

            @Schema(example = "Vendedor", allowableValues = {"Administrador", "Vendedor", "Cliente"})
            @NotBlank(message = "Selecciona el tipo de usuario.")
            String tipo,

            @Schema(example = "Región Metropolitana de Santiago")
            @NotBlank(message = "Selecciona una región.") @Size(max = 100)
            String region,

            @Schema(example = "Puente Alto")
            @NotBlank(message = "Selecciona una comuna.") @Size(max = 100)
            String comuna,

            @Schema(example = "Av. Concha y Toro 1820")
            @NotBlank(message = "La dirección es obligatoria.") @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.")
            String direccion) {
    }

    @Schema(description = "Usuario sin datos sensibles (nunca incluye la contraseña)")
    public record UsuarioResponse(
            String run,
            String nombre,
            String apellidos,
            String correo,
            LocalDate fechaNacimiento,
            String telefono,
            @Schema(example = "Cliente") String tipo,
            String region,
            String comuna,
            String direccion,
            int puntos,
            String codigoReferido,
            String referidoPor,
            boolean descuentoDuoc) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(), u.getFechaNacimiento(),
                    u.getTelefono(), u.getRol().getEtiqueta(), u.getRegion(), u.getComuna(), u.getDireccion(), u.getPuntos(),
                    u.getCodigoReferido(), u.getReferidoPor(), u.isDescuentoDuoc());
        }
    }
}
