package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioRequest;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.security.UsuarioPrincipal;
import cl.duoc.levelup.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Mantenedor de usuarios: todo el controlador es exclusivo del Administrador. */
@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize(Permisos.ADMIN)
@SecurityRequirement(name = OpenApiConfig.BEARER)
@Tag(name = "Usuarios")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "El rol no es Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
})
public class UsuarioController {

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios", description = "Filtros opcionales por texto (RUN, nombre, correo) y por tipo.")
    public List<UsuarioResponse> listar(
            @RequestParam(required = false) String q,
            @Parameter(example = "Cliente") @RequestParam(required = false) String tipo) {
        return usuarios.listar(q, tipo);
    }

    @GetMapping("/{run}")
    @Operation(summary = "Obtener usuario por RUN")
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public UsuarioResponse obtener(@PathVariable String run) {
        return usuarios.obtener(run);
    }

    @PostMapping
    @Operation(summary = "Crear usuario", description = "El Administrador puede crear Administradores, Vendedores o Clientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "RUN o correo repetido", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarios.crear(req));
    }

    @PutMapping("/{run}")
    @Operation(summary = "Actualizar usuario",
            description = "El RUN no cambia. Si se envía contraseña, se reemplaza y se cierran las sesiones abiertas de ese usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "409", description = "Correo repetido", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Dejaría el sistema sin Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public UsuarioResponse actualizar(@PathVariable String run, @Valid @RequestBody UsuarioRequest req) {
        return usuarios.actualizar(run, req);
    }

    @DeleteMapping("/{run}")
    @Operation(summary = "Eliminar usuario", description = "No se puede eliminar la propia cuenta ni al último Administrador. Sus órdenes se conservan.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable String run, @AuthenticationPrincipal UsuarioPrincipal yo) {
        usuarios.eliminar(run, yo);
        return ResponseEntity.noContent().build();
    }
}
