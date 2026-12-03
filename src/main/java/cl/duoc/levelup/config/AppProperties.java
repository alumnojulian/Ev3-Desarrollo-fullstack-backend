package cl.duoc.levelup.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

/** Propiedades propias de la aplicación (bloque "app" de application.yml). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cookie cookie, Cors cors, Login login) {

    public record Jwt(String secret, String issuer, Duration accessTokenTtl, Duration refreshTokenTtl) {
    }

    public record Cookie(boolean secure, String sameSite) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Login(int maxIntentos, Duration bloqueo) {
    }
}
