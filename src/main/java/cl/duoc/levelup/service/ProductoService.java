package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.ProductoDtos.ProductoRequest;
import cl.duoc.levelup.dto.ProductoDtos.ProductoResponse;
import cl.duoc.levelup.exception.ConflictoException;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.exception.ValidacionException;
import cl.duoc.levelup.model.Categoria;
import cl.duoc.levelup.model.Producto;
import cl.duoc.levelup.model.ProductoImagen;
import cl.duoc.levelup.repository.ProductoImagenRepository;
import cl.duoc.levelup.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas del catálogo:
 *  - Código único (sin importar mayúsculas), precio ≥ 0, stock entero ≥ 0, categoría existente.
 *  - Imagen opcional de hasta 300 KB (PNG, JPG, WebP, GIF o SVG); sin imagen se usa la de la categoría.
 *  - Estado de stock calculado: ok, crítico (stock ≤ stock crítico) o agotado.
 */
@Service
public class ProductoService {

    public static final int MAX_IMAGEN_BYTES = 300 * 1024;
    private static final String DISTRIBUIDOR_POR_DEFECTO = "Level-Up Gamer";
    private static final Pattern DATA_URL = Pattern.compile("^data:(image/[a-z0-9.+-]+);base64,(.+)$", Pattern.DOTALL);
    private static final Pattern RUTA_ESTATICA = Pattern.compile("^img/[A-Za-z0-9_./-]+$");
    private static final Set<String> TIPOS_PERMITIDOS = Set.of("image/png", "image/jpeg", "image/webp", "image/gif", "image/svg+xml");

    private final ProductoRepository productos;
    private final ProductoImagenRepository imagenes;
    private final CategoriaService categorias;

    public ProductoService(ProductoRepository productos, ProductoImagenRepository imagenes, CategoriaService categorias) {
        this.productos = productos;
        this.imagenes = imagenes;
        this.categorias = categorias;
    }

    /** Catálogo completo con filtros opcionales. Una sola consulta (la categoría viene con JOIN). */
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(String q, String categoria, String estado) {
        String texto = q == null ? "" : q.trim().toLowerCase();
        return productos.findAllConCategoria().stream()
                .filter(p -> categoria == null || categoria.isBlank() || p.getCategoria().getNombre().equalsIgnoreCase(categoria.trim()))
                .filter(p -> texto.isEmpty() || (p.getNombre() + " " + p.getCodigo() + " " + p.getCategoria().getNombre() + " "
                        + (p.getFabricante() == null ? "" : p.getFabricante())).toLowerCase().contains(texto))
                .filter(p -> estado == null || estado.isBlank()
                        || ("critico".equalsIgnoreCase(estado) ? !"ok".equals(p.estadoStock()) : p.estadoStock().equalsIgnoreCase(estado)))
                .map(this::respuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(String codigo) {
        return respuesta(buscar(codigo));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest req) {
        String codigo = req.codigo() == null ? "" : req.codigo().trim().toUpperCase();
        if (codigo.isEmpty()) throw new ValidacionException("codigo", "El código del producto es obligatorio.");
        if (productos.existsByCodigoIgnoreCase(codigo)) throw new ConflictoException("codigo", "Ya existe un producto con ese código.");

        Producto p = new Producto();
        p.setCodigo(codigo);
        aplicarDatos(p, req);
        procesarImagen(p, req.imagen(), true);
        // El id es asignado (el código), por eso save() hace merge y devuelve la instancia administrada
        return respuesta(productos.save(p));
    }

    @Transactional
    public ProductoResponse actualizar(String codigo, ProductoRequest req) {
        Producto p = buscar(codigo);
        aplicarDatos(p, req);
        procesarImagen(p, req.imagen(), false);
        productos.flush(); // actualiza "actualizadoEn" (cambia la URL de la imagen y el navegador no usa la vieja)
        return respuesta(p);
    }

    @Transactional
    public void eliminar(String codigo) {
        Producto p = buscar(codigo);
        imagenes.deleteById(p.getCodigo());
        productos.delete(p);
    }

    @Transactional(readOnly = true)
    public ProductoImagen imagen(String codigo) {
        return imagenes.findById(codigo.trim().toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("El producto " + codigo + " no tiene imagen propia."));
    }

    // ---------- auxiliares ----------

    private Producto buscar(String codigo) {
        String c = codigo == null ? "" : codigo.trim().toUpperCase();
        return productos.findConCategoria(c).orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el producto " + c + "."));
    }

    private void aplicarDatos(Producto p, ProductoRequest req) {
        Categoria categoria = categorias.porNombre(req.categoria());
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion() == null ? "" : req.descripcion().trim());
        p.setPrecio(req.precio());
        p.setStock(req.stock());
        p.setStockCritico(req.stockCritico());
        p.setCategoria(categoria);
        p.setFabricante(req.fabricante() == null ? "" : req.fabricante().trim());
        p.setDistribuidor(req.distribuidor() == null || req.distribuidor().isBlank() ? DISTRIBUIDOR_POR_DEFECTO : req.distribuidor().trim());
    }

    /**
     * imagen = null  → al crear, imagen de la categoría; al editar, se mantiene la actual.
     * imagen = data:image/...;base64,...  → se guarda como imagen propia (máx. 300 KB).
     * imagen = img/productos/...          → ruta estática del frontend.
     */
    private void procesarImagen(Producto p, String imagen, boolean esNuevo) {
        if (imagen == null || imagen.isBlank() || imagen.contains("/api/v1/productos/")) {
            if (esNuevo) {
                p.setImagen(p.getCategoria().getImagenPorDefecto());
                p.setTieneImagenPropia(false);
            }
            return;
        }
        Matcher m = DATA_URL.matcher(imagen.trim());
        if (m.matches()) {
            String tipo = m.group(1);
            if (!TIPOS_PERMITIDOS.contains(tipo)) {
                throw new ValidacionException("imagen", "El archivo debe ser una imagen PNG, JPG, WebP, GIF o SVG.");
            }
            byte[] bytes;
            try {
                bytes = Base64.getDecoder().decode(m.group(2).trim());
            } catch (IllegalArgumentException e) {
                throw new ValidacionException("imagen", "La imagen enviada no es válida.");
            }
            if (bytes.length > MAX_IMAGEN_BYTES) {
                throw new ValidacionException("imagen", "La imagen pesa " + Math.round(bytes.length / 1024.0) + " KB y el máximo es 300 KB.");
            }
            ProductoImagen img = imagenes.findById(p.getCodigo()).orElseGet(() -> new ProductoImagen(p.getCodigo(), bytes, tipo));
            img.setDatos(bytes);
            img.setTipoContenido(tipo);
            imagenes.save(img);
            p.setTieneImagenPropia(true);
            p.marcarActualizacion();
            return;
        }
        String ruta = imagen.trim();
        if (!RUTA_ESTATICA.matcher(ruta).matches() || ruta.contains("..")) {
            throw new ValidacionException("imagen", "La imagen debe ser un archivo (data URL) o una ruta img/productos/...");
        }
        if (p.isTieneImagenPropia()) imagenes.deleteById(p.getCodigo());
        p.setImagen(ruta);
        p.setTieneImagenPropia(false);
    }

    ProductoResponse respuesta(Producto p) {
        Categoria c = p.getCategoria();
        String imagen = p.isTieneImagenPropia() ? urlImagen(p)
                : (p.getImagen() != null ? p.getImagen() : c.getImagenPorDefecto());
        return new ProductoResponse(p.getCodigo(), p.getNombre(), p.getDescripcion(), p.getPrecio(), p.getStock(),
                p.getStockCritico(), c.getNombre(), c.getId(), p.getFabricante(), p.getDistribuidor(), imagen, p.estadoStock());
    }

    /** URL absoluta de la imagen; el parámetro v cambia cuando se edita el producto (evita ver una imagen vieja en caché). */
    private String urlImagen(Producto p) {
        long version = p.getActualizadoEn() == null ? 0 : p.getActualizadoEn().toEpochSecond(ZoneOffset.UTC);
        String ruta = "/api/v1/productos/" + p.getCodigo() + "/imagen";
        if (RequestContextHolder.getRequestAttributes() == null) return ruta + "?v=" + version;
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(ruta).queryParam("v", version).toUriString();
    }
}
