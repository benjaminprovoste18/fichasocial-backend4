package cl.duoc.fichasocial.dto;

import cl.duoc.fichasocial.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Lo que envia el administrador para crear o editar un usuario.
// Al editar, la clave puede venir vacia y se mantiene la anterior.
public record UsuarioFormDTO(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String email,
        @Size(max = 64, message = "La clave no puede tener más de 64 caracteres") String password,
        @NotNull(message = "El rol es obligatorio") Rol rol,
        Boolean activo
) {
}
