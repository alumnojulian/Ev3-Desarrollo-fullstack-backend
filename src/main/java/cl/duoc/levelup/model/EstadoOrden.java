package cl.duoc.levelup.model;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Estados de una orden y las transiciones permitidas:
 * Pendiente → Pagada → Enviada → Entregada, y Cancelada desde Pendiente o Pagada.
 * Entregada y Cancelada son estados finales.
 */
public enum EstadoOrden {
    PENDIENTE("Pendiente"),
    PAGADA("Pagada"),
    ENVIADA("Enviada"),
    ENTREGADA("Entregada"),
    CANCELADA("Cancelada");

    private final String etiqueta;

    EstadoOrden(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public Set<EstadoOrden> siguientesPermitidos() {
        return switch (this) {
            case PENDIENTE -> EnumSet.of(PAGADA, CANCELADA);
            case PAGADA -> EnumSet.of(ENVIADA, CANCELADA);
            case ENVIADA -> EnumSet.of(ENTREGADA);
            case ENTREGADA, CANCELADA -> EnumSet.noneOf(EstadoOrden.class);
        };
    }

    public boolean puedeCambiarA(EstadoOrden nuevo) {
        return siguientesPermitidos().contains(nuevo);
    }

    public static Optional<EstadoOrden> desde(String valor) {
        if (valor == null) return Optional.empty();
        String v = valor.trim();
        return Arrays.stream(values())
                .filter(e -> e.etiqueta.equalsIgnoreCase(v) || e.name().equalsIgnoreCase(v))
                .findFirst();
    }
}
