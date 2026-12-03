package cl.duoc.levelup.security;

import cl.duoc.levelup.config.AppProperties;
import cl.duoc.levelup.exception.TokenInvalidoException;
import cl.duoc.levelup.model.RefreshToken;
import cl.duoc.levelup.model.Usuario;
import cl.duoc.levelup.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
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

/**
 * Refresh tokens opacos (256 bits aleatorios) guardados como hash SHA-256.
 * Renovación con ROTACIÓN: cada refresh token sirve una sola vez y se cambia por uno nuevo.
 * Si alguien reutiliza un token ya rotado (señal de robo), se revocan todas las sesiones del usuario.
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    /** Margen para dos pestañas que renuevan a la vez con el mismo token (no es un robo). */
    private static final Duration GRACIA_CONCURRENCIA = Duration.ofSeconds(10);

    public record Rotacion(Usuario usuario, String nuevoToken) {
    }

    private final RefreshTokenRepository repo;
    private final Duration duracion;
    private final SecureRandom aleatorio = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repo, AppProperties props) {
        this.repo = repo;
        this.duracion = props.jwt().refreshTokenTtl();
    }

    @Transactional
    public String emitir(Usuario usuario) {
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant ahora = Instant.now();
        repo.save(new RefreshToken(hash(token), usuario, ahora, ahora.plus(duracion)));
        return token;
    }

    /** Valida el refresh token recibido, lo revoca y entrega uno nuevo. */
    @Transactional(noRollbackFor = TokenInvalidoException.class)
    public Rotacion rotar(String token) {
        if (token == null || token.isBlank()) {
            throw new TokenInvalidoException("No hay una sesión activa.");
        }
        Instant ahora = Instant.now();
        RefreshToken actual = repo.findByTokenHash(hash(token))
                .orElseThrow(() -> new TokenInvalidoException("La sesión no es válida. Inicia sesión nuevamente."));
        Usuario usuario = actual.getUsuario();

        if (actual.isRevocado()) {
            boolean carreraEntrePestanas = actual.isReemplazado() && actual.getRevocadoEn() != null
                    && actual.getRevocadoEn().plus(GRACIA_CONCURRENCIA).isAfter(ahora);
            if (carreraEntrePestanas) {
                return new Rotacion(usuario, emitir(usuario));
            }
            repo.revocarTodosDeUsuario(usuario.getId(), ahora);
            log.warn("Reutilización de refresh token detectada para el usuario {}: se cerraron todas sus sesiones", usuario.getId());
            throw new TokenInvalidoException("Por seguridad cerramos tu sesión. Inicia sesión nuevamente.");
        }
        if (actual.expirado(ahora)) {
            actual.revocar(ahora, false);
            throw new TokenInvalidoException("Tu sesión expiró. Inicia sesión nuevamente.");
        }
        actual.revocar(ahora, true);
        return new Rotacion(usuario, emitir(usuario));
    }

    @Transactional
    public void revocar(String token) {
        if (token == null || token.isBlank()) return;
        repo.findByTokenHash(hash(token)).ifPresent(t -> {
            if (!t.isRevocado()) t.revocar(Instant.now(), false);
        });
    }

    @Transactional
    public void revocarTodos(Long usuarioId) {
        repo.revocarTodosDeUsuario(usuarioId, Instant.now());
    }

    @Transactional
    public void eliminarDeUsuario(Long usuarioId) {
        repo.eliminarDeUsuario(usuarioId);
    }

    /** Limpieza diaria (4:00) de tokens vencidos hace más de un día. */
    @Scheduled(cron = "0 0 4 * * *")
    @Transactional
    public void limpiarVencidos() {
        int borrados = repo.eliminarExpirados(Instant.now().minus(Duration.ofDays(1)));
        if (borrados > 0) log.info("Se eliminaron {} refresh tokens vencidos", borrados);
    }

    public Duration getDuracion() {
        return duracion;
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
