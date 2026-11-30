package cl.duoc.fichasocial.dto;

import java.time.LocalDate;

// Version liviana de la ficha (API v2): solo lo que necesita la tabla del listado
// y los totales ya calculados en el backend. Pesa mucho menos que la ficha completa.
public record FichaResumenDTO(
        String id,
        String nombre,
        String comuna,
        String region,
        LocalDate fechaDefuncion,
        long totalBienes,
        long totalDeudasPendientes,
        long totalBeneficiosPendientes,
        boolean tienePendientes
) {
}
