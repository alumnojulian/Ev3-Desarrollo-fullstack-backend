package cl.duoc.levelup.exception;

/** 400: un dato no cumple una validación que depende de otros datos (edad mínima, categoría inexistente...). */
public class ValidacionException extends RuntimeException {
    private final String campo;

    public ValidacionException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
