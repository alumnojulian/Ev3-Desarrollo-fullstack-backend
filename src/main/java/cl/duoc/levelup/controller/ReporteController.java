package cl.duoc.levelup.controller;

import cl.duoc.levelup.config.OpenApiConfig;
import cl.duoc.levelup.dto.ContactoDtos.ResumenResponse;
import cl.duoc.levelup.security.Permisos;
import cl.duoc.levelup.security.UsuarioPrincipal;
import cl.duoc.levelup.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class ReporteController {

    private final ReporteService reportes;

    public ReporteController(ReporteService reportes) {
        this.reportes = reportes;
    }

    @GetMapping("/resumen")
    @PreAuthorize(Permisos.PERSONAL)
    @Operation(summary = "Indicadores del dashboard (Administrador y Vendedor)",
            description = "Productos, stock crítico, órdenes y ventas. Usuarios y mensajes sin leer solo para Administrador.")
    public ResumenResponse resumen(@AuthenticationPrincipal UsuarioPrincipal yo) {
        return reportes.resumen(yo);
    }
}
