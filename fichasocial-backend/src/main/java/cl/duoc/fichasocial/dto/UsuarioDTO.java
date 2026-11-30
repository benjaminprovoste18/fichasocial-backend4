package cl.duoc.fichasocial.dto;

import cl.duoc.fichasocial.model.Rol;

import java.time.LocalDateTime;

// Datos publicos de un usuario (nunca se devuelve la clave)
public record UsuarioDTO(
        Long id,
        String nombre,
        String email,
        Rol rol,
        boolean activo,
        LocalDateTime fechaCreacion
) {
}
