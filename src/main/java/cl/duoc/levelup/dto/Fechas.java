package cl.duoc.levelup.dto;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Las fechas viajan con su zona horaria (ej. 2026-11-28T13:03:06-03:00) para que el navegador las muestre bien. */
final class Fechas {

    private Fechas() {
    }

    static OffsetDateTime conZona(LocalDateTime fecha) {
        return fecha == null ? null : fecha.atZone(ZoneId.systemDefault()).toOffsetDateTime().withNano(0);
    }
}
