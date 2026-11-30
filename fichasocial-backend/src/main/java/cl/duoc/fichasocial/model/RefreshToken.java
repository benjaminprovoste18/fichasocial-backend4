package cl.duoc.fichasocial.model;

import jakarta.persistence.*;
import java.time.Instant;

// Token de renovacion. En la base solo se guarda su hash (SHA-256),
// asi si alguien lee la tabla no puede usar los tokens.
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(nullable = false)
    private boolean revocado = false;

    @Column(name = "revocado_en")
    private Instant revocadoEn;

    public RefreshToken() {
    }

    public RefreshToken(String tokenHash, Usuario usuario, Instant expiraEn) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.expiraEn = expiraEn;
    }

    public boolean estaVencido() {
        return Instant.now().isAfter(expiraEn);
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public Usuario getUsuario() { return usuario; }
    public Instant getExpiraEn() { return expiraEn; }
    public boolean isRevocado() { return revocado; }
    public Instant getRevocadoEn() { return revocadoEn; }

    public void revocar() {
        this.revocado = true;
        this.revocadoEn = Instant.now();
    }
}
