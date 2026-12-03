package cl.duoc.levelup.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Refresh token emitido a un usuario. Solo se guarda el hash SHA-256 del token: si alguien leyera
 * la base de datos no podría usar los tokens. Cada token sirve una sola vez (rotación).
 */
@Entity
@Table(name = "refresh_tokens", indexes = @Index(name = "idx_refresh_usuario", columnList = "usuario_id"))
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(nullable = false)
    private boolean revocado;

    @Column(name = "revocado_en")
    private Instant revocadoEn;

    /** true si se revocó porque fue cambiado por uno nuevo (rotación), false si fue por logout o seguridad. */
    @Column(nullable = false)
    private boolean reemplazado;

    public RefreshToken() {
    }

    public RefreshToken(String tokenHash, Usuario usuario, Instant creadoEn, Instant expiraEn) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.creadoEn = creadoEn;
        this.expiraEn = expiraEn;
    }

    public boolean expirado(Instant ahora) {
        return !expiraEn.isAfter(ahora);
    }

    public void revocar(Instant ahora, boolean porRotacion) {
        this.revocado = true;
        this.revocadoEn = ahora;
        this.reemplazado = porRotacion;
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public Usuario getUsuario() { return usuario; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getExpiraEn() { return expiraEn; }
    public boolean isRevocado() { return revocado; }
    public Instant getRevocadoEn() { return revocadoEn; }
    public boolean isReemplazado() { return reemplazado; }
}
