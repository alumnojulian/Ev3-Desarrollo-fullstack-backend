package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.ProductoDtos.CategoriaRequest;
import cl.duoc.levelup.dto.ProductoDtos.CategoriaResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías")
public class CategoriaController {

    private final CategoriaService categorias;

    public CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    @Operation(summary = "Listar categorías con su cantidad de productos (público)")
    public ResponseEntity<List<CategoriaResponse>> listar() {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(categorias.listar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una categoría (público)")
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public CategoriaResponse obtener(@PathVariable Long id) {
        return categorias.obtener(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Crear categoría (Administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creada"),
            @ApiResponse(responseCode = "403", description = "El rol no es Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre repetido", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoriaResponse> crear(@Valid @RequestBody CategoriaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categorias.crear(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Actualizar categoría (Administrador)")
    public CategoriaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest req) {
        return categorias.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Eliminar categoría (Administrador)", description = "Solo si no tiene productos.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "422", description = "Tiene productos", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        categorias.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
