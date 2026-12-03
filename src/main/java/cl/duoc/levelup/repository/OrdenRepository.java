package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.EstadoOrden;
import cl.duoc.levelup.model.Orden;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrdenRepository extends JpaRepository<Orden, Long> {

    /** Órdenes con sus líneas en una sola consulta, de la más reciente a la más antigua. */
    @EntityGraph(attributePaths = "items")
    @Query("select distinct o from Orden o order by o.fecha desc, o.id desc")
    List<Orden> findAllConItems();

    @EntityGraph(attributePaths = "items")
    @Query("select distinct o from Orden o where o.usuario.id = :usuarioId order by o.fecha desc, o.id desc")
    List<Orden> findDeUsuario(@Param("usuarioId") Long usuarioId);

    @EntityGraph(attributePaths = {"items", "usuario"})
    @Query("select o from Orden o where o.id = :id")
    Optional<Orden> findConItems(@Param("id") Long id);

    @Query("select coalesce(sum(o.total), 0) from Orden o where o.estado <> :excluido")
    BigDecimal sumarVentas(@Param("excluido") EstadoOrden excluido);

    /** Al eliminar un usuario sus órdenes se conservan (con el nombre y correo guardados en la orden). */
    @Modifying
    @Query("update Orden o set o.usuario = null where o.usuario.id = :usuarioId")
    int desvincularUsuario(@Param("usuarioId") Long usuarioId);
}
