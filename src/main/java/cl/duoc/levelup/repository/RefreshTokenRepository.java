package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.RefreshToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revocado = true, t.revocadoEn = :ahora, t.reemplazado = false "
            + "where t.usuario.id = :usuarioId and t.revocado = false")
    int revocarTodosDeUsuario(@Param("usuarioId") Long usuarioId, @Param("ahora") Instant ahora);

    @Modifying
    @Query("delete from RefreshToken t where t.usuario.id = :usuarioId")
    int eliminarDeUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("delete from RefreshToken t where t.expiraEn < :limite")
    int eliminarExpirados(@Param("limite") Instant limite);
}
