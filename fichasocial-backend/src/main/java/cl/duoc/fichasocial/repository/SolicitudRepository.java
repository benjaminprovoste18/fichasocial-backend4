package cl.duoc.fichasocial.repository;

import cl.duoc.fichasocial.model.*;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    // EntityGraph: trae el usuario y la ficha en la misma consulta (evita el problema N+1)
    @EntityGraph(attributePaths = {"usuario", "ficha"})
    List<Solicitud> findAllByOrderByFechaCreacionDesc();

    @EntityGraph(attributePaths = {"usuario", "ficha"})
    List<Solicitud> findByEstadoOrderByFechaCreacionDesc(EstadoSolicitud estado);

    @EntityGraph(attributePaths = {"usuario", "ficha"})
    List<Solicitud> findByUsuarioOrderByFechaCreacionDesc(Usuario usuario);

    @EntityGraph(attributePaths = {"usuario", "ficha"})
    Optional<Solicitud> findWithDetalleById(Long id);

    boolean existsByUsuarioAndFichaAndTipoAndEstadoIn(Usuario usuario, Ficha ficha, TipoSolicitud tipo,
                                                       Collection<EstadoSolicitud> estados);

    boolean existsByFichaAndEstadoIn(Ficha ficha, Collection<EstadoSolicitud> estados);

    List<Solicitud> findByFicha(Ficha ficha);

    List<Solicitud> findByUsuario(Usuario usuario);
}
