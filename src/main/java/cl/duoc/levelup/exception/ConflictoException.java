package cl.duoc.levelup.exception;

/** 409: el dato choca con otro ya existente (RUN, correo o código repetido). Indica el campo afectado. */
public class ConflictoException extends RuntimeException {
    private final String campo;

    public ConflictoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
