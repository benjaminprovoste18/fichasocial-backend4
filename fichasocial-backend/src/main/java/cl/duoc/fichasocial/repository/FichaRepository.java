package cl.duoc.fichasocial.repository;

import cl.duoc.fichasocial.model.Ficha;
import cl.duoc.fichasocial.model.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaRepository extends JpaRepository<Ficha, String> {

    List<Ficha> findAllByOrderByNombreAsc();

    boolean existsByRegion(Region region);
}
