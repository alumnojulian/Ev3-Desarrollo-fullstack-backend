package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.ProductoDtos.ProductoRequest;
import cl.duoc.levelup.dto.ProductoDtos.ProductoResponse;
import cl.duoc.levelup.exception.ErrorResponse;
import cl.duoc.levelup.model.ProductoImagen;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService productos;

    public ProductoController(ProductoService productos) {
        this.productos = productos;
    }

    @GetMapping
    @Operation(summary = "Listar el catálogo (público)",
            description = "Filtros opcionales. Responde con ETag: si el catálogo no cambió, el navegador recibe 304 sin cuerpo.")
    public ResponseEntity<List<ProductoResponse>> listar(
            @Parameter(description = "Texto a buscar en nombre, código, categoría o fabricante") @RequestParam(required = false) String q,
            @Parameter(description = "Nombre exacto de la categoría", example = "Consolas") @RequestParam(required = false) String categoria,
            @Parameter(description = "ok | critico | agotado (critico incluye agotados)") @RequestParam(required = false) String estado) {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(productos.listar(q, categoria, estado));
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Detalle de un producto (público)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProductoResponse> obtener(@PathVariable String codigo) {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(productos.obtener(codigo));
    }

    @GetMapping(value = "/{codigo}/imagen", produces = {MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_JPEG_VALUE, "image/webp", MediaType.IMAGE_GIF_VALUE, "image/svg+xml"})
    @Operation(summary = "Imagen subida de un producto (público)",
            description = "Se cachea 1 día en el navegador; la URL cambia (?v=) cuando el producto se edita.")
    public ResponseEntity<byte[]> imagen(@PathVariable String codigo) {
        ProductoImagen img = productos.imagen(codigo);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(img.getTipoContenido()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                // Un SVG podría traer scripts: se sirve aislado para que no se ejecute nada
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; sandbox")
                .body(img.getDatos());
    }

    @PostMapping
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Crear producto (Administrador)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "El rol no es Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código repetido", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest req) {
        ProductoResponse creado = productos.crear(req);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{codigo}").buildAndExpand(creado.codigo()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @PutMapping("/{codigo}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Actualizar producto (Administrador)", description = "El código no cambia. Si no se envía imagen se mantiene la actual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "El rol no es Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ProductoResponse actualizar(@PathVariable String codigo, @Valid @RequestBody ProductoRequest req) {
        return productos.actualizar(codigo, req);
    }

    @DeleteMapping("/{codigo}")
    @PreAuthorize(Permisos.ADMIN)
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @Operation(summary = "Eliminar producto (Administrador)", description = "Las órdenes antiguas conservan el nombre y precio del producto.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "403", description = "El rol no es Administrador", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        productos.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }
}
