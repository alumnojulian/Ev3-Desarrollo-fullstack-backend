package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.Cupon;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuponRepository extends JpaRepository<Cupon, String> {
}
