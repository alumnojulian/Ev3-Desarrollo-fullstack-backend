package cl.duoc.levelup.security;

import cl.duoc.levelup.config.AppProperties;
import cl.duoc.levelup.exception.DemasiadosIntentosException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protección contra fuerza bruta: tras N intentos fallidos seguidos para un mismo correo,
 * se bloquea el inicio de sesión de ese correo durante unos minutos.
 */
@Service
public class IntentosLoginService {

    private record Registro(int fallos, Instant bloqueadoHasta) {
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final int maxIntentos;
    private final Duration bloqueo;
    private final Clock reloj;

    @Autowired
    public IntentosLoginService(AppProperties props) {
        this(props.login().maxIntentos(), props.login().bloqueo(), Clock.systemUTC());
    }

    IntentosLoginService(int maxIntentos, Duration bloqueo, Clock reloj) {
        this.maxIntentos = maxIntentos;
        this.bloqueo = bloqueo;
        this.reloj = reloj;
    }

    public void verificar(String correo) {
        Registro r = registros.get(clave(correo));
        if (r != null && r.bloqueadoHasta() != null) {
            long restantes = Duration.between(reloj.instant(), r.bloqueadoHasta()).toSeconds();
            if (restantes > 0) throw new DemasiadosIntentosException(restantes);
            registros.remove(clave(correo));
        }
    }

    public void registrarFallo(String correo) {
        registros.compute(clave(correo), (k, r) -> {
            int fallos = (r == null ? 0 : r.fallos()) + 1;
            Instant hasta = fallos >= maxIntentos ? reloj.instant().plus(bloqueo) : null;
            return new Registro(fallos, hasta);
        });
    }

    public void limpiar(String correo) {
        registros.remove(clave(correo));
    }

    private static String clave(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }
}
