package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.CambioEstadoDTO;
import cl.duoc.fichasocial.dto.SolicitudCrearDTO;
import cl.duoc.fichasocial.dto.SolicitudDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.RecursoNoEncontradoException;
import cl.duoc.fichasocial.exception.ReglaNegocioException;
import cl.duoc.fichasocial.model.*;
import cl.duoc.fichasocial.repository.SolicitudRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// Solicitudes de tramites (equivalen a las ordenes/boletas de la tienda)
@Service
public class SolicitudService {

    private static final List<EstadoSolicitud> ABIERTAS = List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_REVISION);

    private final SolicitudRepository solicitudRepository;
    private final FichaService fichaService;

    public SolicitudService(SolicitudRepository solicitudRepository, FichaService fichaService) {
        this.solicitudRepository = solicitudRepository;
        this.fichaService = fichaService;
    }

    @Transactional(readOnly = true)
    public List<SolicitudDTO> listar(EstadoSolicitud estado) {
        List<Solicitud> lista = estado == null
                ? solicitudRepository.findAllByOrderByFechaCreacionDesc()
                : solicitudRepository.findByEstadoOrderByFechaCreacionDesc(estado);
        return lista.stream().map(Mapeador::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitudDTO> listarDe(Usuario usuario) {
        return solicitudRepository.findByUsuarioOrderByFechaCreacionDesc(usuario).stream().map(Mapeador::aDTO).toList();
    }

    // El personal ve cualquier solicitud; un ciudadano solo las suyas
    @Transactional(readOnly = true)
    public SolicitudDTO buscar(Long id, Usuario quienConsulta) {
        Solicitud solicitud = obtener(id);
        if (quienConsulta.getRol() == Rol.CIUDADANO && !esDueno(solicitud, quienConsulta)) {
            throw new AccessDeniedException("No puedes ver solicitudes de otras personas");
        }
        return Mapeador.aDTO(solicitud);
    }

    @Transactional
    public SolicitudDTO crear(SolicitudCrearDTO datos, Usuario usuario) {
        Ficha ficha = fichaService.obtener(datos.fichaRut());

        // Regla: no se repite el mismo tramite abierto para la misma ficha
        if (solicitudRepository.existsByUsuarioAndFichaAndTipoAndEstadoIn(usuario, ficha, datos.tipo(), ABIERTAS)) {
            throw new ConflictoException("Ya tienes una solicitud de ese tipo en curso para esta ficha");
        }
        // Regla: no tiene sentido pedir el cobro si no quedan beneficios pendientes
        if (datos.tipo() == TipoSolicitud.COBRO_BENEFICIO && ficha.totalBeneficiosPendientes() == 0) {
            throw new ReglaNegocioException("Esta ficha no tiene beneficios pendientes de cobro");
        }
        if (datos.tipo() == TipoSolicitud.ORIENTACION_DEUDAS && ficha.totalDeudasPendientes() == 0) {
            throw new ReglaNegocioException("Esta ficha no tiene deudas pendientes");
        }

        Solicitud solicitud = new Solicitud(usuario, ficha, datos.tipo(), datos.descripcion().trim());
        return Mapeador.aDTO(solicitudRepository.save(solicitud));
    }

    // Flujo de estados: PENDIENTE -> EN_REVISION -> APROBADA / RECHAZADA
    @Transactional
    public SolicitudDTO cambiarEstado(Long id, CambioEstadoDTO datos) {
        Solicitud solicitud = obtener(id);
        EstadoSolicitud actual = solicitud.getEstado();
        EstadoSolicitud nuevo = datos.estado();

        if (!actual.estaAbierta()) {
            throw new ReglaNegocioException("La solicitud ya está " + actual.name().toLowerCase() + " y no se puede modificar");
        }
        if (nuevo == EstadoSolicitud.PENDIENTE || nuevo == actual) {
            throw new ReglaNegocioException("No se puede pasar de " + actual + " a " + nuevo);
        }
        String respuesta = datos.respuesta() == null ? "" : datos.respuesta().trim();
        if (nuevo == EstadoSolicitud.RECHAZADA && respuesta.isEmpty()) {
            throw new ReglaNegocioException("Para rechazar una solicitud debes escribir el motivo");
        }

        solicitud.setEstado(nuevo);
        if (!respuesta.isEmpty()) {
            solicitud.setRespuesta(respuesta);
        }
        solicitud.setFechaActualizacion(LocalDateTime.now());
        return Mapeador.aDTO(solicitud);
    }

    // El admin puede borrar cualquiera; el ciudadano solo cancelar las suyas que siguen pendientes
    @Transactional
    public void eliminar(Long id, Usuario quienElimina) {
        Solicitud solicitud = obtener(id);
        if (quienElimina.getRol() != Rol.ADMIN) {
            if (!esDueno(solicitud, quienElimina)) {
                throw new AccessDeniedException("No puedes cancelar solicitudes de otras personas");
            }
            if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
                throw new ReglaNegocioException("Solo puedes cancelar solicitudes que siguen pendientes");
            }
        }
        solicitudRepository.delete(solicitud);
    }

    private boolean esDueno(Solicitud solicitud, Usuario usuario) {
        return solicitud.getUsuario().getId().equals(usuario.getId());
    }

    private Solicitud obtener(Long id) {
        return solicitudRepository.findWithDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud N° " + id));
    }
}
