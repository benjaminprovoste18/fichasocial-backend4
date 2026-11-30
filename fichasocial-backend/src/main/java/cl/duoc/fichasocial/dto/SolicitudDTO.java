package cl.duoc.fichasocial.dto;

import cl.duoc.fichasocial.model.EstadoSolicitud;
import cl.duoc.fichasocial.model.TipoSolicitud;

import java.time.LocalDateTime;

public record SolicitudDTO(
        Long id,
        TipoSolicitud tipo,
        String descripcion,
        EstadoSolicitud estado,
        String respuesta,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion,
        String fichaRut,
        String fichaNombre,
        Long usuarioId,
        String usuarioNombre,
        String usuarioEmail
) {
}
