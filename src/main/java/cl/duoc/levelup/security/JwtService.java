package cl.duoc.levelup.security;

import cl.duoc.levelup.config.AppProperties;
import cl.duoc.levelup.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Genera y verifica los access tokens (JWT firmados con HMAC-SHA256).
 * El token lleva: sub (correo), rol, nombre, iss, iat, exp y jti. No lleva datos sensibles.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final String issuer;
    private final Duration duracion;

    public JwtService(AppProperties props) {
        byte[] bytes = Decoders.BASE64.decode(props.jwt().secret());
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 256 bits (32 bytes en Base64)");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.issuer = props.jwt().issuer();
        this.duracion = props.jwt().accessTokenTtl();
    }

    public String generarAccessToken(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(usuario.getCorreo())
                .claim("rol", usuario.getRol().getEtiqueta())
                .claim("nombre", usuario.getNombre())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifica firma, emisor y vencimiento. Lanza JwtException (o ExpiredJwtException) si algo falla.
     * Como se exige una firma con nuestra clave, se rechazan tokens alterados o con "alg": "none".
     */
    public Claims validar(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(issuer)
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long segundosDeVida() {
        return duracion.toSeconds();
    }
}
