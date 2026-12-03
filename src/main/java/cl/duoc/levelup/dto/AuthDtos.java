package cl.duoc.levelup.dto;

import cl.duoc.levelup.validation.CorreoPermitido;
import cl.duoc.levelup.validation.RunValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** DTOs de autenticación: login, registro y respuesta con el access token. */
public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Credenciales para iniciar sesión")
    public record LoginRequest(
            @Schema(example = "admin@duoc.cl")
            @NotBlank(message = "El correo es obligatorio.")
            @Email(message = "Escribe un correo con formato válido.")
            String correo,

            @Schema(example = "admin123")
            @NotBlank(message = "La contraseña es obligatoria.")
            String password) {
    }

    @Schema(description = "Datos para que un visitante cree su cuenta de Cliente")
    public record RegistroRequest(
            @Schema(example = "187654327", description = "Sin puntos ni guion")
            @NotBlank(message = "El RUN es obligatorio.") @RunValido
            String run,

            @Schema(example = "Javiera")
            @NotBlank(message = "El nombre es obligatorio.") @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
            String nombre,

            @Schema(example = "Rojas Soto")
            @NotBlank(message = "Los apellidos son obligatorios.") @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
            String apellidos,

            @Schema(example = "javiera@duoc.cl")
            @NotBlank(message = "El correo es obligatorio.") @Email(message = "Escribe un correo con formato válido.")
            @Size(max = 100, message = "El correo no puede superar los 100 caracteres.") @CorreoPermitido
            String correo,

            @Schema(example = "clave123", description = "Entre 4 y 10 caracteres")
            @NotBlank(message = "La contraseña es obligatoria.")
            @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
            String password,

            @Schema(example = "2001-04-20")
            @NotNull(message = "La fecha de nacimiento es obligatoria.") @Past(message = "La fecha de nacimiento debe estar en el pasado.")
            LocalDate fechaNacimiento,

            @Schema(example = "+56 9 1234 5678")
            @Pattern(regexp = "^$|^(\\+?56)?[ -]?9([ -]?\\d){8}$", message = "Ingresa un móvil chileno, por ejemplo +56 9 1234 5678.")
            String telefono,

            @Schema(example = "Región Metropolitana de Santiago")
            @NotBlank(message = "Selecciona una región.") @Size(max = 100)
            String region,

            @Schema(example = "San Bernardo")
            @NotBlank(message = "Selecciona una comuna.") @Size(max = 100)
            String comuna,

            @Schema(example = "Freire 857")
            @NotBlank(message = "La dirección es obligatoria.") @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.")
            String direccion,

            @Schema(example = "LUPCAMIL", description = "Código de referido de quien te invitó (opcional)")
            @Pattern(regexp = "^$|^[A-Za-z0-9]{6,10}$", message = "El código de referido lleva entre 6 y 10 letras o números.")
            String referido) {
    }

    @Schema(description = "Sesión iniciada. El refresh token viaja en la cookie HttpOnly 'lug_refresh', nunca en el cuerpo.")
    public record AuthResponse(
            @Schema(description = "JWT firmado (HS256) que se envía en la cabecera Authorization: Bearer <token>")
            String accessToken,
            @Schema(example = "Bearer")
            String tokenType,
            @Schema(description = "Segundos de vida del access token", example = "900")
            long expiraEn,
            UsuarioDtos.UsuarioResponse usuario) {
    }

    public record RegistroResponse(
            UsuarioDtos.UsuarioResponse usuario,
            @Schema(example = "Tu referente ganó 100 puntos LevelUp gracias a ti.")
            String mensajeReferido) {
    }
}
