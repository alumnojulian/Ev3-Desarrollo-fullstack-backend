package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.Rol;
import cl.duoc.levelup.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    Optional<Usuario> findByRun(String run);

    Optional<Usuario> findByCodigoReferido(String codigoReferido);

    boolean existsByRun(String run);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCodigoReferido(String codigoReferido);

    long countByRol(Rol rol);
}
