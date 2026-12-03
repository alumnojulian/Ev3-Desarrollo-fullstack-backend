package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.ProductoDtos.CategoriaRequest;
import cl.duoc.levelup.dto.ProductoDtos.CategoriaResponse;
import cl.duoc.levelup.exception.ConflictoException;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.exception.ReglaNegocioException;
import cl.duoc.levelup.exception.ValidacionException;
import cl.duoc.levelup.model.Categoria;
import cl.duoc.levelup.repository.CategoriaRepository;
import cl.duoc.levelup.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        Map<Long, Long> conteo = new HashMap<>();
        productos.contarPorCategoria().forEach(fila -> conteo.put((Long) fila[0], (Long) fila[1]));
        return categorias.findAll(Sort.by("id")).stream()
                .map(c -> respuesta(c, conteo.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        Categoria c = buscar(id);
        return respuesta(c, productos.countByCategoriaId(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest req) {
        String nombre = req.nombre().trim();
        if (categorias.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("nombre", "Ya existe una categoría con ese nombre.");
        }
        Categoria c = categorias.save(new Categoria(nombre, vacioANull(req.imagenPorDefecto())));
        return respuesta(c, 0);
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest req) {
        Categoria c = buscar(id);
        String nombre = req.nombre().trim();
        categorias.findByNombreIgnoreCase(nombre)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new ConflictoException("nombre", "Ya existe una categoría con ese nombre.");
                });
        c.setNombre(nombre);
        c.setImagenPorDefecto(vacioANull(req.imagenPorDefecto()));
        return respuesta(c, productos.countByCategoriaId(id));
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria c = buscar(id);
        long cantidad = productos.countByCategoriaId(id);
        if (cantidad > 0) {
            throw new ReglaNegocioException("No puedes eliminar la categoría \"" + c.getNombre() + "\" porque tiene "
                    + cantidad + " producto(s). Muévelos o elimínalos primero.");
        }
        categorias.delete(c);
    }

    /** Usado por el servicio de productos: la categoría llega por nombre desde el formulario. */
    @Transactional(readOnly = true)
    public Categoria porNombre(String nombre) {
        return categorias.findByNombreIgnoreCase(nombre == null ? "" : nombre.trim())
                .orElseThrow(() -> new ValidacionException("categoria", "Selecciona una categoría válida."));
    }

    private Categoria buscar(Long id) {
        return categorias.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("No encontramos la categoría " + id + "."));
    }

    private static CategoriaResponse respuesta(Categoria c, long cantidad) {
        return new CategoriaResponse(c.getId(), c.getNombre(), c.getImagenPorDefecto(), cantidad);
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
