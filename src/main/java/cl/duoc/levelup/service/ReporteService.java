package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.ContactoDtos.ResumenResponse;
import cl.duoc.levelup.model.EstadoOrden;
import cl.duoc.levelup.model.Rol;
import cl.duoc.levelup.repository.MensajeContactoRepository;
import cl.duoc.levelup.repository.OrdenRepository;
import cl.duoc.levelup.repository.ProductoRepository;
import cl.duoc.levelup.repository.UsuarioRepository;
import cl.duoc.levelup.security.UsuarioPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores del dashboard en UNA petición (en vez de que el frontend descargue productos,
 * órdenes y usuarios completos solo para contarlos). Los datos de usuarios y mensajes solo
 * se entregan al Administrador.
 */
@Service
public class ReporteService {

    private final ProductoRepository productos;
    private final OrdenRepository ordenes;
    private final UsuarioRepository usuarios;
    private final MensajeContactoRepository mensajes;

    public ReporteService(ProductoRepository productos, OrdenRepository ordenes, UsuarioRepository usuarios,
                          MensajeContactoRepository mensajes) {
        this.productos = productos;
        this.ordenes = ordenes;
        this.usuarios = usuarios;
        this.mensajes = mensajes;
    }

    @Transactional(readOnly = true)
    public ResumenResponse resumen(UsuarioPrincipal actor) {
        boolean esAdmin = actor.getRol() == Rol.ADMINISTRADOR;
        return new ResumenResponse(
                productos.count(),
                productos.contarCriticosOAgotados(),
                ordenes.count(),
                ordenes.sumarVentas(EstadoOrden.CANCELADA),
                esAdmin ? usuarios.count() : null,
                esAdmin ? mensajes.countByLeidoFalse() : null);
    }
}
