package cl.duoc.levelup.security;

import cl.duoc.levelup.config.AppProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Cookie que transporta el refresh token:
 *  - HttpOnly: JavaScript no puede leerla (protege ante XSS).
 *  - SameSite: el navegador no la envía desde otros sitios (protege ante CSRF).
 *  - Path=/api/v1/auth: solo viaja a los endpoints de autenticación, no a cada petición.
 *  - Secure: solo por HTTPS (activar en producción con COOKIE_SECURE=true).
 */
@Component
public class RefreshCookie {

    public static final String NOMBRE = "lug_refresh";
    public static final String RUTA = "/api/v1/auth";

    private final AppProperties.Cookie config;
    private final Duration duracion;

    public RefreshCookie(AppProperties props) {
        this.config = props.cookie();
        this.duracion = props.jwt().refreshTokenTtl();
    }

    public ResponseCookie crear(String token) {
        return base(token).maxAge(duracion).build();
    }

    public ResponseCookie borrar() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String valor) {
        return ResponseCookie.from(NOMBRE, valor)
                .httpOnly(true)
                .secure(config.secure())
                .sameSite(config.sameSite())
                .path(RUTA);
    }
}
