package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.SuscripcionNewsletter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuscripcionNewsletterRepository extends JpaRepository<SuscripcionNewsletter, Long> {

    boolean existsByCorreoIgnoreCase(String correo);

    List<SuscripcionNewsletter> findAllByOrderByFechaDesc();
}
