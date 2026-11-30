package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.AuthRespuestaDTO;
import cl.duoc.fichasocial.dto.ErrorDTO;
import cl.duoc.fichasocial.dto.LoginDTO;
import cl.duoc.fichasocial.dto.RegistroDTO;
import cl.duoc.fichasocial.dto.UsuarioDTO;
import cl.duoc.fichasocial.exception.NoAutorizadoException;
import cl.duoc.fichasocial.security.UsuarioActual;
import cl.duoc.fichasocial.service.AuthService;
import cl.duoc.fichasocial.service.Mapeador;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "1. Autenticación", description = "Login, registro y manejo de la sesión con JWT")
public class AuthController {

    // nombre y ruta de la cookie del refresh token: solo viaja a /api/v1/auth
    static final String COOKIE_REFRESH = "fs_refresh";
    private static final String RUTA_COOKIE = "/api/v1/auth";

    private final AuthService authService;
    private final UsuarioActual usuarioActual;
    private final boolean cookieSegura;

    public AuthController(AuthService authService, UsuarioActual usuarioActual,
                          @Value("${app.jwt.cookie-segura}") boolean cookieSegura) {
        this.authService = authService;
        this.usuarioActual = usuarioActual;
        this.cookieSegura = cookieSegura;
    }

    @PostMapping("/login")
    @SecurityRequirements // publico
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve el access token (JWT) en el cuerpo y deja el refresh token en una cookie httpOnly.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login correcto"),
            @ApiResponse(responseCode = "400", description = "Faltan datos o el correo no es válido"),
            @ApiResponse(responseCode = "401", description = "Correo o clave incorrectos, o cuenta desactivada")
    })
    public ResponseEntity<AuthRespuestaDTO> login(@Valid @RequestBody LoginDTO datos) {
        return conCookie(HttpStatus.OK, authService.login(datos));
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Crear cuenta de ciudadano",
            description = "Registro público. Siempre crea el usuario con rol CIUDADANO y deja la sesión iniciada.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (clave débil, correo mal escrito...)"),
            @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    })
    public ResponseEntity<AuthRespuestaDTO> registro(@Valid @RequestBody RegistroDTO datos) {
        return conCookie(HttpStatus.CREATED, authService.registrar(datos));
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Renovar el access token",
            description = "Usa la cookie del refresh token para entregar un JWT nuevo. El refresh token se rota (se cambia por uno nuevo). "
                    + "El frontend lo llama al recargar la página y cuando el JWT vence.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token renovado"),
            @ApiResponse(responseCode = "401", description = "No hay cookie, el token expiró o fue revocado")
    })
    public ResponseEntity<?> refresh(
            @Parameter(hidden = true) @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        try {
            return conCookie(HttpStatus.OK, authService.renovar(refreshToken));
        } catch (NoAutorizadoException e) {
            // si el refresh no sirve, se responde 401 y se borra la cookie
            // para que el navegador no lo siga mandando
            ErrorDTO error = new ErrorDTO(401, "Unauthorized", e.getMessage(), List.of(), RUTA_COOKIE + "/refresh");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, borrarCookie().toString())
                    .body(error);
        }
    }

    @PostMapping("/logout")
    @SecurityRequirements
    @Operation(summary = "Cerrar sesión", description = "Revoca el refresh token y borra la cookie.")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true) @CookieValue(name = COOKIE_REFRESH, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, borrarCookie().toString())
                .build();
    }

    @GetMapping("/me")
    @Operation(summary = "Datos del usuario logueado")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actual"),
            @ApiResponse(responseCode = "401", description = "Sin token o token vencido")
    })
    public UsuarioDTO me() {
        return Mapeador.aDTO(usuarioActual.obtener());
    }

    private ResponseEntity<AuthRespuestaDTO> conCookie(HttpStatus estado, AuthService.Sesion sesion) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_REFRESH, sesion.refreshToken())
                .httpOnly(true)              // JavaScript no la puede leer (protege contra XSS)
                .secure(cookieSegura)        // true cuando se use https
                .sameSite("Strict")          // no se envia desde otros sitios (protege contra CSRF)
                .path(RUTA_COOKIE)
                .maxAge(authService.getDuracionRefreshSegundos())
                .build();
        return ResponseEntity.status(estado)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(sesion.respuesta());
    }

    private ResponseCookie borrarCookie() {
        return ResponseCookie.from(COOKIE_REFRESH, "")
                .httpOnly(true)
                .secure(cookieSegura)
                .sameSite("Strict")
                .path(RUTA_COOKIE)
                .maxAge(0)
                .build();
    }
}
