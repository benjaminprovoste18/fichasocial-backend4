package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.UsuarioDTO;
import cl.duoc.fichasocial.dto.UsuarioFormDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.RecursoNoEncontradoException;
import cl.duoc.fichasocial.exception.ReglaNegocioException;
import cl.duoc.fichasocial.model.Rol;
import cl.duoc.fichasocial.model.Usuario;
import cl.duoc.fichasocial.repository.RefreshTokenRepository;
import cl.duoc.fichasocial.repository.SolicitudRepository;
import cl.duoc.fichasocial.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SolicitudRepository solicitudRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RefreshTokenRepository refreshTokenRepository,
                          SolicitudRepository solicitudRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.solicitudRepository = solicitudRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAll(Sort.by("id")).stream().map(Mapeador::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO buscar(Long id) {
        return Mapeador.aDTO(obtener(id));
    }

    @Transactional
    public UsuarioDTO crear(UsuarioFormDTO datos) {
        String email = datos.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("Ya existe un usuario con el correo " + email);
        }
        validarClave(datos.password(), true);

        Usuario usuario = new Usuario(datos.nombre().trim(), email, passwordEncoder.encode(datos.password()), datos.rol());
        usuario.setActivo(datos.activo() == null || datos.activo());
        return Mapeador.aDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioDTO actualizar(Long id, UsuarioFormDTO datos, Usuario quienEdita) {
        Usuario usuario = obtener(id);
        String email = datos.email().trim().toLowerCase();

        usuarioRepository.findByEmailIgnoreCase(email)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("Ya existe un usuario con el correo " + email);
                });

        boolean activo = datos.activo() == null ? usuario.isActivo() : datos.activo();
        boolean dejaDeSerAdmin = usuario.getRol() == Rol.ADMIN && usuario.isActivo()
                && (datos.rol() != Rol.ADMIN || !activo);

        // Reglas: el admin no se puede quitar el rol a si mismo ni dejar el sistema sin admin
        if (dejaDeSerAdmin && usuario.getId().equals(quienEdita.getId())) {
            throw new ReglaNegocioException("No puedes quitarte el rol de administrador ni desactivar tu propia cuenta");
        }
        if (dejaDeSerAdmin && usuarioRepository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new ConflictoException("Debe quedar al menos un administrador activo");
        }

        usuario.setNombre(datos.nombre().trim());
        usuario.setEmail(email);
        usuario.setRol(datos.rol());
        usuario.setActivo(activo);

        if (datos.password() != null && !datos.password().isBlank()) {
            validarClave(datos.password(), false);
            usuario.setPassword(passwordEncoder.encode(datos.password()));
            refreshTokenRepository.revocarTodos(usuario); // con clave nueva se cierran sus sesiones
        }
        if (!activo) {
            refreshTokenRepository.revocarTodos(usuario);
        }
        return Mapeador.aDTO(usuario);
    }

    @Transactional
    public void eliminar(Long id, Usuario quienElimina) {
        Usuario usuario = obtener(id);
        if (usuario.getId().equals(quienElimina.getId())) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta");
        }
        if (usuario.getRol() == Rol.ADMIN && usuario.isActivo()
                && usuarioRepository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new ConflictoException("Debe quedar al menos un administrador activo");
        }
        solicitudRepository.deleteAll(solicitudRepository.findByUsuario(usuario));
        refreshTokenRepository.borrarDeUsuario(usuario);
        usuarioRepository.delete(usuario);
    }

    private void validarClave(String clave, boolean obligatoria) {
        if (clave == null || clave.isBlank()) {
            if (obligatoria) {
                throw new ReglaNegocioException("La clave es obligatoria");
            }
            return;
        }
        if (clave.length() < 8 || !clave.matches(".*[A-Za-z].*") || !clave.matches(".*\\d.*")) {
            throw new ReglaNegocioException("La clave debe tener al menos 8 caracteres, con letras y números");
        }
    }

    private Usuario obtener(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }
}
