package cl.duoc.levelup.exception;

/** 429: demasiados intentos fallidos de inicio de sesión. */
public class DemasiadosIntentosException extends RuntimeException {
    private final long segundosRestantes;

    public DemasiadosIntentosException(long segundosRestantes) {
        super("Demasiados intentos fallidos. Espera " + Math.max(1, (segundosRestantes + 59) / 60)
                + " minuto(s) antes de volver a intentarlo.");
        this.segundosRestantes = segundosRestantes;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
