package cl.duoc.levelup.exception;

/** 401: refresh token ausente, vencido, revocado o reutilizado. */
public class TokenInvalidoException extends RuntimeException {
    public TokenInvalidoException(String mensaje) {
        super(mensaje);
    }
}
