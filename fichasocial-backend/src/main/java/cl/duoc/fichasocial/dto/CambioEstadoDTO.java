package cl.duoc.fichasocial.dto;

import cl.duoc.fichasocial.model.EstadoSolicitud;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambioEstadoDTO(
        @NotNull(message = "El nuevo estado es obligatorio") EstadoSolicitud estado,
        @Size(max = 500) String respuesta
) {
}
