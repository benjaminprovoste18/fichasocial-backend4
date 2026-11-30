package cl.duoc.fichasocial.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

// Forma del JSON de una ficha. Es la misma que usaba el frontend con json-server,
// asi los componentes de React no tuvieron que cambiar.
public record FichaDTO(
        @NotBlank(message = "El RUT es obligatorio")
        String id,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede tener más de 120 caracteres")
        String nombre,

        @NotNull(message = "La fecha de nacimiento es obligatoria")
        @Past(message = "La fecha de nacimiento debe ser pasada")
        LocalDate fechaNacimiento,

        @NotNull(message = "La fecha de defunción es obligatoria")
        @PastOrPresent(message = "La fecha de defunción no puede ser futura")
        LocalDate fechaDefuncion,

        @NotBlank(message = "La comuna es obligatoria")
        @Size(max = 60)
        String comuna,

        @NotBlank(message = "La región es obligatoria")
        String region,

        @NotBlank(message = "El estado civil es obligatorio")
        @Size(max = 30)
        String estadoCivil,

        @Valid List<FamiliarDTO> familia,
        @Valid List<BienDTO> bienes,
        @Valid List<DeudaDTO> deudas,
        @Valid List<BeneficioDTO> beneficios,
        @Valid List<DocumentoDTO> documentos
) {

    public record FamiliarDTO(
            @NotBlank(message = "El nombre del familiar es obligatorio") @Size(max = 120) String nombre,
            @NotBlank(message = "El parentesco es obligatorio") @Size(max = 40) String parentesco) {
    }

    public record BienDTO(
            @NotBlank(message = "El tipo de bien es obligatorio") @Size(max = 40) String tipo,
            @NotBlank(message = "La descripción del bien es obligatoria") @Size(max = 150) String descripcion,
            @PositiveOrZero(message = "El avalúo no puede ser negativo") long avaluo) {
    }

    public record DeudaDTO(
            @NotBlank(message = "La institución es obligatoria") @Size(max = 120) String institucion,
            @PositiveOrZero(message = "El monto no puede ser negativo") long monto,
            @NotBlank @Pattern(regexp = "pendiente|pagada", message = "El estado de la deuda debe ser pendiente o pagada")
            String estado) {
    }

    public record BeneficioDTO(
            @NotBlank(message = "El nombre del beneficio es obligatorio") @Size(max = 120) String nombre,
            @PositiveOrZero(message = "El monto no puede ser negativo") long monto,
            @NotBlank @Pattern(regexp = "pendiente|cobrado", message = "El estado del beneficio debe ser pendiente o cobrado")
            String estado) {
    }

    public record DocumentoDTO(
            @NotBlank(message = "El nombre del documento es obligatorio") @Size(max = 120) String nombre,
            @NotBlank @Pattern(regexp = "emitido|en trámite|pendiente",
                    message = "El estado del documento debe ser emitido, en trámite o pendiente")
            String estado) {
    }
}
