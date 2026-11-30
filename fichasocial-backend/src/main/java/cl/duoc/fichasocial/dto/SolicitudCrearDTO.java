package cl.duoc.fichasocial.dto;

import cl.duoc.fichasocial.model.TipoSolicitud;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SolicitudCrearDTO(
        @NotBlank(message = "El RUT de la ficha es obligatorio") String fichaRut,
        @NotNull(message = "El tipo de trámite es obligatorio") TipoSolicitud tipo,
        @NotBlank(message = "Cuéntanos qué necesitas")
        @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres")
        String descripcion
) {
}
