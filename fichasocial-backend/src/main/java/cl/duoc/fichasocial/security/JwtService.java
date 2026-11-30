package cl.duoc.fichasocial.security;

import cl.duoc.fichasocial.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

// Genera y verifica los access token (JWT firmados con HMAC-SHA).
// El token lleva el correo (subject), el id, el nombre y el rol del usuario.
@Service
public class JwtService {

    private final SecretKey llave;
    private final Duration duracion;

    public JwtService(@Value("${app.jwt.secreto}") String secretoBase64,
                      @Value("${app.jwt.expiracion-minutos}") long minutos) {
        this.llave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.duracion = Duration.ofMinutes(minutos);
    }

    public String generarToken(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("id", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol().name())
                .issuer("fichasocial-backend")
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(llave)
                .compact();
    }

    // Devuelve los datos del token si la firma es valida y no esta vencido.
    // Si algo falla lanza JwtException.
    public Claims validarToken(String token) {
        return Jwts.parser()
                .verifyWith(llave)
                .requireIssuer("fichasocial-backend")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean esValido(String token) {
        try {
            validarToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // segundos que dura un access token (el frontend lo usa para saber cuando renovar)
    public long getDuracionSegundos() {
        return duracion.toSeconds();
    }
}
