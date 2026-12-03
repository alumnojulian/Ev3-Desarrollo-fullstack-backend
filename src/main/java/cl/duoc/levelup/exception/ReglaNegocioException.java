package cl.duoc.levelup.exception;

/** 422: la petición es válida pero rompe una regla del negocio (stock insuficiente, último administrador...). */
public class ReglaNegocioException extends RuntimeException {
    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
