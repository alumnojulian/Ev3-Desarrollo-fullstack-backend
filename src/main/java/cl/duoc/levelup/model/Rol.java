package cl.duoc.levelup.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Roles del sistema. En la API se muestran con su etiqueta ("Administrador", "Vendedor", "Cliente"),
 * igual que en el frontend; en Spring Security se transforman en las autoridades ROLE_ADMINISTRADOR, etc.
 */
public enum Rol {
    ADMINISTRADOR("Administrador"),
    VENDEDOR("Vendedor"),
    CLIENTE("Cliente");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String autoridad() {
        return "ROLE_" + name();
    }

    /** Acepta la etiqueta ("Vendedor") o el nombre del enum ("VENDEDOR"). */
    public static Optional<Rol> desde(String valor) {
        if (valor == null) return Optional.empty();
        String v = valor.trim();
        return Arrays.stream(values())
                .filter(r -> r.etiqueta.equalsIgnoreCase(v) || r.name().equalsIgnoreCase(v))
                .findFirst();
    }

    public boolean esPersonalInterno() {
        return this == ADMINISTRADOR || this == VENDEDOR;
    }
}
