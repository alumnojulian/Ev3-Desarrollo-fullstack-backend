package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.AuthDtos.AuthResponse;
import cl.duoc.levelup.dto.AuthDtos.LoginRequest;
import cl.duoc.levelup.dto.AuthDtos.RegistroRequest;
import cl.duoc.levelup.dto.AuthDtos.RegistroResponse;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.exception.GlobalExceptionHandler;
import cl.duoc.levelup.exception.TokenInvalidoException;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.security.RefreshCookie;
import cl.duoc.levelup.security.UsuarioPrincipal;
import cl.duoc.levelup.service.AuthService;
import cl.duoc.levelup.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación")
public class AuthController {

    private final AuthService auth;
    private final UsuarioService usuarios;
    private final RefreshCookie cookie;

    public AuthController(AuthService auth, UsuarioService usuarios, RefreshCookie cookie) {
        this.auth = auth;
        this.usuarios = usuarios;
        this.cookie = cookie;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Valida correo y contraseña. Devuelve el access token (JWT, 15 min) y deja el refresh token "
                    + "en la cookie HttpOnly 'lug_refresh' (7 días). Tras 5 intentos fallidos el correo se bloquea 5 minutos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión iniciada"),
            @ApiResponse(responseCode = "400", description = "Datos incompletos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "429", description = "Demasiados intentos fallidos", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        AuthService.SesionEmitida sesion = auth.login(req);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.crear(sesion.refreshToken()).toString())
                .body(sesion.respuesta());
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar un cliente",
            description = "Crea una cuenta de Cliente (mayor de 18). Correo Duoc → 20 % de descuento de por vida. "
                    + "Si trae un código de referido válido, el referente suma 100 puntos LevelUp.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (RUN, correo, edad, referido...)", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "RUN o correo ya registrados", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<RegistroResponse> registro(@Valid @RequestBody RegistroRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarios.registrarCliente(req));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el access token",
            description = "Usa el refresh token de la cookie HttpOnly (el navegador la envía solo). Lo invalida y entrega uno nuevo "
                    + "(rotación). Si un refresh token ya usado se vuelve a presentar, se cierran todas las sesiones del usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token renovado"),
            @ApiResponse(responseCode = "401", description = "Sin sesión, vencida o revocada", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> refresh(
            @Parameter(hidden = true) @CookieValue(name = RefreshCookie.NOMBRE, required = false) String refreshToken,
            HttpServletRequest request) {
        try {
            AuthService.SesionEmitida sesion = auth.renovar(refreshToken);
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.crear(sesion.refreshToken()).toString())
                    .body(sesion.respuesta());
        } catch (TokenInvalidoException e) {
            // Se borra la cookie inválida para que el navegador no la siga enviando
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, cookie.borrar().toString())
                    .body(GlobalExceptionHandler.cuerpo(HttpStatus.UNAUTHORIZED, e.getMessage(), request, null));
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión", description = "Revoca el refresh token en la base de datos y borra la cookie.")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true) @CookieValue(name = RefreshCookie.NOMBRE, required = false) String refreshToken) {
        auth.logout(refreshToken);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.borrar().toString()).build();
    }

    @GetMapping("/me")
    @PreAuthorize(Permisos.CON_SESION)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Perfil del usuario con sesión", description = "Datos actualizados (puntos, nivel, descuento) del dueño del token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil"),
            @ApiResponse(responseCode = "401", description = "Sin token o token vencido", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public UsuarioResponse me(@AuthenticationPrincipal UsuarioPrincipal yo) {
        return usuarios.perfil(yo.getId());
    }
}
