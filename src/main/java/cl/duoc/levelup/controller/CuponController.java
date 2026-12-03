package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.CuponDtos.CuponRequest;
import cl.duoc.levelup.dto.CuponDtos.CuponResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.service.CuponService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cupones")
@Tag(name = "Cupones")
public class CuponController {

    private final CuponService cupones;

    public CuponController(CuponService cupones) {
        this.cupones = cupones;
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Consultar un cupón activo (público)", description = "Lo usa el carrito para mostrar el descuento antes de pagar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cupón vigente"),
            @ApiResponse(responseCode = "404", description = "No existe o está inactivo", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public CuponResponse obtener(@PathVariable String codigo) {
        return cupones.obtenerActivo(codigo);
    }

    @GetMapping
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Listar todos los cupones (Administrador)")
    public List<CuponResponse> listar() {
        return cupones.listar();
    }

    @PostMapping
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Crear cupón (Administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "409", description = "Código repetido", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CuponResponse> crear(@Valid @RequestBody CuponRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cupones.crear(req));
    }

    @PutMapping("/{codigo}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Actualizar cupón (Administrador)")
    public CuponResponse actualizar(@PathVariable String codigo, @Valid @RequestBody CuponRequest req) {
        return cupones.actualizar(codigo, req);
    }

    @DeleteMapping("/{codigo}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Eliminar cupón (Administrador)")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        cupones.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }
}
