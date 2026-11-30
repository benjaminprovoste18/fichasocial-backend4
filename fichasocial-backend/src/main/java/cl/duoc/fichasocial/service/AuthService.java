package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.AuthRespuestaDTO;
import cl.duoc.fichasocial.dto.LoginDTO;
import cl.duoc.fichasocial.dto.RegistroDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.NoAutorizadoException;
import cl.duoc.fichasocial.model.RefreshToken;
import cl.duoc.fichasocial.model.Rol;
import cl.duoc.fichasocial.model.Usuario;
import cl.duoc.fichasocial.repository.RefreshTokenRepository;
import cl.duoc.fichasocial.repository.UsuarioRepository;
import cl.duoc.fichasocial.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

// Login, registro, renovacion y cierre de sesion.
//
// Se usan dos tokens:
// - access token (JWT, 15 min): va en el header Authorization de cada peticion.
// - refresh token (aleatorio, 7 dias): va en una cookie httpOnly y sirve solo para pedir
//   un access token nuevo. Cada vez que se usa se cambia por otro (rotacion).
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Duration duracionRefresh;
    private final Duration gracia;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UsuarioRepository usuarioRepository, RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.jwt.refresh-dias}") long diasRefresh,
                       @Value("${app.jwt.gracia-segundos:10}") long segundosGracia) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.duracionRefresh = Duration.ofDays(diasRefresh);
        this.gracia = Duration.ofSeconds(segundosGracia);
    }

    // Resultado interno: la respuesta JSON + el refresh token para ponerlo en la cookie
    public record Sesion(AuthRespuestaDTO respuesta, String refreshToken) {
    }

    @Transactional
    public Sesion login(LoginDTO datos) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(datos.email().trim())
                .orElseThrow(() -> new NoAutorizadoException("Correo o clave incorrectos"));

        // mismo mensaje si el correo no existe o la clave es mala (no se da pista)
        if (!passwordEncoder.matches(datos.password(), usuario.getPassword())) {
            throw new NoAutorizadoException("Correo o clave incorrectos");
        }
        if (!usuario.isActivo()) {
            throw new NoAutorizadoException("Tu cuenta está desactivada. Contacta al administrador");
        }
        return crearSesion(usuario);
    }

    // Registro publico: siempre crea un CIUDADANO (nadie se puede registrar como admin)
    @Transactional
    public Sesion registrar(RegistroDTO datos) {
        String email = datos.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("Ya existe una cuenta con el correo " + email);
        }
        Usuario usuario = new Usuario(datos.nombre().trim(), email,
                passwordEncoder.encode(datos.password()), Rol.CIUDADANO);
        usuarioRepository.save(usuario);
        return crearSesion(usuario);
    }

    @Transactional(noRollbackFor = NoAutorizadoException.class)
    public Sesion renovar(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new NoAutorizadoException("No hay una sesión activa");
        }
        RefreshToken guardado = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> new NoAutorizadoException("La sesión no es válida"));

        Usuario usuario = guardado.getUsuario();

        // Si alguien usa un token que ya fue cambiado, puede ser un token robado:
        // se cierran todas las sesiones de ese usuario por seguridad.
        if (guardado.isRevocado()) {
            // Excepcion: si se cambio hace muy poco (ej: dos pestanas renovando al mismo tiempo)
            // no es un robo, solo se rechaza esta peticion y el navegador reintenta con la cookie nueva.
            boolean recien = guardado.getRevocadoEn() != null
                    && guardado.getRevocadoEn().isAfter(Instant.now().minus(gracia));
            if (!recien) {
                refreshTokenRepository.revocarTodos(usuario);
            }
            throw new NoAutorizadoException("La sesión no es válida. Vuelve a iniciar sesión");
        }
        if (guardado.estaVencido() || !usuario.isActivo()) {
            guardado.revocar();
            throw new NoAutorizadoException("La sesión expiró. Vuelve a iniciar sesión");
        }

        // rotacion: el token usado se revoca y se entrega uno nuevo
        guardado.revocar();
        return crearSesion(usuario);
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .ifPresent(RefreshToken::revocar);
    }

    public long getDuracionRefreshSegundos() {
        return duracionRefresh.toSeconds();
    }

    private Sesion crearSesion(Usuario usuario) {
        String accessToken = jwtService.generarToken(usuario);

        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokenRepository.save(new RefreshToken(hash(refreshToken), usuario, Instant.now().plus(duracionRefresh)));

        AuthRespuestaDTO respuesta = new AuthRespuestaDTO(accessToken, "Bearer",
                jwtService.getDuracionSegundos(), Mapeador.aDTO(usuario));
        return new Sesion(respuesta, refreshToken);
    }

    static String hash(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
