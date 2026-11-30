package cl.duoc.fichasocial.dto;

// Respuesta del login/registro/refresh. El refresh token NO va aqui:
// viaja en una cookie httpOnly que JavaScript no puede leer.
public record AuthRespuestaDTO(
        String accessToken,
        String tipo,
        long expiraEn,
        UsuarioDTO usuario
) {
}
