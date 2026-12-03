package cl.duoc.levelup.security;

/**
 * Expresiones de @PreAuthorize reutilizadas por los controladores.
 * Es la misma matriz de permisos que usa el frontend en src/lib/permisos.js.
 */
public final class Permisos {

    private Permisos() {
    }

    public static final String ADMIN = "hasRole('ADMINISTRADOR')";
    public static final String PERSONAL = "hasAnyRole('ADMINISTRADOR', 'VENDEDOR')";
    public static final String CON_SESION = "isAuthenticated()";
}
