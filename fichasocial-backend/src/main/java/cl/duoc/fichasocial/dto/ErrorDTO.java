package cl.duoc.fichasocial.dto;

import java.time.LocalDateTime;
import java.util.List;

// Formato comun de todos los errores de la API, asi el frontend siempre
// sabe donde leer el mensaje.
public record ErrorDTO(
        int estado,
        String error,
        String mensaje,
        List<String> detalles,
        String ruta,
        LocalDateTime fecha
) {
    public ErrorDTO(int estado, String error, String mensaje, List<String> detalles, String ruta) {
        this(estado, error, mensaje, detalles, ruta, LocalDateTime.now());
    }
}
