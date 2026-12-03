package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, String> {

    /** Trae la categoría en la misma consulta (evita el problema N+1 al listar el catálogo). */
    @EntityGraph(attributePaths = "categoria")
    @Query("select p from Producto p order by p.codigo")
    List<Producto> findAllConCategoria();

    @EntityGraph(attributePaths = "categoria")
    @Query("select p from Producto p where p.codigo = :codigo")
    Optional<Producto> findConCategoria(@Param("codigo") String codigo);

    /**
     * Bloquea las filas de los productos que se van a comprar (SELECT ... FOR UPDATE) para que dos
     * compras simultáneas no vendan el mismo stock dos veces.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.codigo in :codigos")
    List<Producto> findParaActualizarStock(@Param("codigos") Collection<String> codigos);

    boolean existsByCodigoIgnoreCase(String codigo);

    long countByCategoriaId(Long categoriaId);

    /** Cantidad de productos por categoría en una sola consulta: filas [categoriaId, cantidad]. */
    @Query("select p.categoria.id, count(p) from Producto p group by p.categoria.id")
    List<Object[]> contarPorCategoria();

    @Query("select count(p) from Producto p where p.stock <= 0 or (p.stockCritico is not null and p.stock <= p.stockCritico)")
    long contarCriticosOAgotados();
}
