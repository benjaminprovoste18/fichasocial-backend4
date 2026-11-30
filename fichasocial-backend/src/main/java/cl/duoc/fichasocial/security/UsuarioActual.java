package cl.duoc.fichasocial.security;

import cl.duoc.fichasocial.exception.NoAutorizadoException;
import cl.duoc.fichasocial.model.Usuario;
import cl.duoc.fichasocial.repository.UsuarioRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Ayuda para saber que usuario hizo la peticion (el que dejo el JwtAuthFilter)
@Component
public class UsuarioActual {

    private final UsuarioRepository usuarioRepository;

    public UsuarioActual(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario obtener() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            throw new NoAutorizadoException("Debes iniciar sesión");
        }
        return usuarioRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new NoAutorizadoException("Debes iniciar sesión"));
    }
}
