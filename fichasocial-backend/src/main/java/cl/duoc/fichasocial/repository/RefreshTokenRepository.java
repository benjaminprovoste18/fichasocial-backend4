package cl.duoc.fichasocial.repository;

import cl.duoc.fichasocial.model.RefreshToken;
import cl.duoc.fichasocial.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // Revoca todas las sesiones de un usuario (logout total o token robado)
    @Modifying
    @Query("update RefreshToken r set r.revocado = true, r.revocadoEn = :ahora where r.usuario = :usuario and r.revocado = false")
    int revocarTodos(@Param("usuario") Usuario usuario, @Param("ahora") Instant ahora);

    default int revocarTodos(Usuario usuario) {
        return revocarTodos(usuario, Instant.now());
    }

    @Modifying
    @Query("delete from RefreshToken r where r.usuario = :usuario")
    void borrarDeUsuario(@Param("usuario") Usuario usuario);
}
