package cl.duoc.fichasocial.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegionDTO(
        Long id,
        @NotBlank(message = "El nombre de la región es obligatorio")
        @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres")
        String nombre
) {
}
