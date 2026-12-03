package cl.duoc.levelup.model;

public enum TipoCupon {
    /** Descuento en porcentaje sobre el subtotal (valor = 10 → 10 %). */
    PORCENTAJE,
    /** Descuento de un monto fijo en pesos (nunca mayor que el subtotal). */
    MONTO
}
