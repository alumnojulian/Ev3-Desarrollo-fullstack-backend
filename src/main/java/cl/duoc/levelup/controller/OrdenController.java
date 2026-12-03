package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.OrdenDtos.CambioEstadoRequest;
import cl.duoc.levelup.dto.OrdenDtos.OrdenRequest;
import cl.duoc.levelup.dto.OrdenDtos.OrdenResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.security.UsuarioPrincipal;
import cl.duoc.levelup.service.OrdenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ordenes")
@SecurityRequirement(name = OpenApiConfig.BEARER)
@Tag(name = "Órdenes")
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Rol sin permiso", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
})
public class OrdenController {

    private final OrdenService ordenes;

    public OrdenController(OrdenService ordenes) {
        this.ordenes = ordenes;
    }

    @PostMapping
    @PreAuthorize(Permisos.CON_SESION)
    @Operation(summary = "Pagar el carrito (crear orden)",
            description = "Recalcula precios desde la base de datos, valida stock, aplica el mayor descuento (Duoc 20 % o cupón), "
                    + "crea la orden LUG-000N en estado Pendiente y descuenta el stock, todo en una transacción.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Orden creada"),
            @ApiResponse(responseCode = "400", description = "Carrito vacío, cupón inválido o compra mínima no alcanzada", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Stock insuficiente o producto inexistente", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<OrdenResponse> crear(@Valid @RequestBody OrdenRequest req, @AuthenticationPrincipal UsuarioPrincipal yo) {
        OrdenResponse orden = ordenes.crear(req, yo);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(orden.id()).toUri();
        return ResponseEntity.created(ubicacion).body(orden);
    }

    @GetMapping
    @PreAuthorize(Permisos.PERSONAL)
    @Operation(summary = "Listar todas las órdenes (Administrador y Vendedor)")
    public List<OrdenResponse> listar() {
        return ordenes.listarTodas();
    }

    @GetMapping("/mias")
    @PreAuthorize(Permisos.CON_SESION)
    @Operation(summary = "Historial del usuario con sesión (Mis pedidos)")
    public List<OrdenResponse> mias(@AuthenticationPrincipal UsuarioPrincipal yo) {
        return ordenes.listarMias(yo);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.CON_SESION)
    @Operation(summary = "Detalle de una orden", description = "El cliente solo puede ver sus propias órdenes; el personal ve todas.")
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public OrdenResponse obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioPrincipal yo) {
        return ordenes.obtener(id, yo);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize(Permisos.PERSONAL)
    @Operation(summary = "Cambiar estado (Administrador y Vendedor)",
            description = "Flujo: Pendiente → Pagada → Enviada → Entregada. Cancelar (desde Pendiente o Pagada) devuelve el stock.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "422", description = "Transición no permitida", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public OrdenResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest req) {
        return ordenes.cambiarEstado(id, req.estado());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    @Operation(summary = "Eliminar orden (Administrador)", description = "Solo órdenes Canceladas o Entregadas.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "422", description = "La orden sigue abierta", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        ordenes.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
