package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.OrdenDtos.ItemRequest;
import cl.duoc.levelup.dto.OrdenDtos.OrdenRequest;
import cl.duoc.levelup.dto.OrdenDtos.OrdenResponse;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.exception.ReglaNegocioException;
import cl.duoc.levelup.exception.ValidacionException;
import cl.duoc.levelup.model.*;
import cl.duoc.levelup.repository.OrdenRepository;
import cl.duoc.levelup.repository.ProductoRepository;
import cl.duoc.levelup.repository.UsuarioRepository;
import cl.duoc.levelup.security.UsuarioPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Proceso de compra (todo dentro de una transacción):
 *  1. Bloquea las filas de los productos (SELECT ... FOR UPDATE).
 *  2. Verifica existencia y stock de cada línea.
 *  3. Calcula subtotal con los PRECIOS DE LA BASE DE DATOS (no los que mande el navegador).
 *  4. Aplica el mayor descuento entre Duoc 20 % y el cupón.
 *  5. Crea la orden LUG-000N en estado Pendiente y descuenta el stock.
 * Si algo falla, no se guarda nada (rollback).
 */
@Service
public class OrdenService {

    private final OrdenRepository ordenes;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final CuponService cupones;
    private final CalculadoraDescuentos calculadora;

    public OrdenService(OrdenRepository ordenes, ProductoRepository productos, UsuarioRepository usuarios,
                        CuponService cupones, CalculadoraDescuentos calculadora) {
        this.ordenes = ordenes;
        this.productos = productos;
        this.usuarios = usuarios;
        this.cupones = cupones;
        this.calculadora = calculadora;
    }

    @Transactional
    public OrdenResponse crear(OrdenRequest req, UsuarioPrincipal actor) {
        Usuario cliente = usuarios.findById(actor.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Tu cuenta ya no existe."));

        // Agrupa líneas repetidas del mismo producto
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (ItemRequest item : req.items()) {
            cantidades.merge(item.codigo().trim().toUpperCase(), item.cantidad(), Integer::sum);
        }

        Map<String, Producto> porCodigo = productos.findParaActualizarStock(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getCodigo, Function.identity()));

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<String, Integer> linea : cantidades.entrySet()) {
            Producto p = porCodigo.get(linea.getKey());
            if (p == null) {
                throw new ReglaNegocioException("El producto " + linea.getKey() + " ya no está disponible. Quítalo del carrito.");
            }
            if (linea.getValue() > p.getStock()) {
                throw new ReglaNegocioException(p.getStock() == 0
                        ? p.getNombre() + " está sin stock por ahora. Quítalo del carrito."
                        : "No hay stock suficiente de " + p.getNombre() + ": quedan " + p.getStock() + " unidades. Ajusta la cantidad.");
            }
            subtotal = subtotal.add(p.getPrecio().multiply(BigDecimal.valueOf(linea.getValue())));
        }

        Cupon cupon = null;
        if (req.cupon() != null && !req.cupon().isBlank()) {
            cupon = cupones.paraCompra(req.cupon());
            if (!calculadora.cumpleMinimo(cupon, subtotal)) {
                throw new ValidacionException("cupon", "Este cupón requiere una compra mínima de " + clp(cupon.getMinimo()) + ".");
            }
        }
        CalculadoraDescuentos.Resultado descuento = calculadora.calcular(subtotal, cliente.isDescuentoDuoc(), cupon);

        Orden orden = new Orden();
        orden.setUsuario(cliente);
        orden.setCorreo(cliente.getCorreo());
        orden.setCliente(cliente.nombreCompleto());
        orden.setSubtotal(subtotal);
        orden.setDescuento(descuento.descuento());
        orden.setOrigenDescuento(descuento.origen());
        orden.setCodigoCupon(cupon == null ? null : cupon.getCodigo());
        orden.setTotal(subtotal.subtract(descuento.descuento()));
        orden.setEstado(EstadoOrden.PENDIENTE);
        cantidades.forEach((codigo, cantidad) -> {
            Producto p = porCodigo.get(codigo);
            orden.agregarItem(new DetalleOrden(p.getCodigo(), p.getNombre(), p.getPrecio(), cantidad));
            p.descontarStock(cantidad);
        });

        ordenes.save(orden);
        orden.setNumero(String.format("LUG-%04d", orden.getId()));
        return OrdenResponse.de(orden);
    }

    @Transactional(readOnly = true)
    public List<OrdenResponse> listarTodas() {
        return ordenes.findAllConItems().stream().map(OrdenResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<OrdenResponse> listarMias(UsuarioPrincipal actor) {
        return ordenes.findDeUsuario(actor.getId()).stream().map(OrdenResponse::de).toList();
    }

    /** Un cliente solo puede ver sus propias órdenes; Administrador y Vendedor ven todas. */
    @Transactional(readOnly = true)
    public OrdenResponse obtener(Long id, UsuarioPrincipal actor) {
        Orden o = buscar(id);
        boolean esDuenio = o.getUsuario() != null && o.getUsuario().getId().equals(actor.getId());
        if (!esDuenio && !actor.esPersonalInterno()) {
            throw new AccessDeniedException("Solo puedes ver tus propias órdenes.");
        }
        return OrdenResponse.de(o);
    }

    /** Cambia el estado respetando el flujo. Si se cancela, el stock vuelve al catálogo. */
    @Transactional
    public OrdenResponse cambiarEstado(Long id, String estado) {
        EstadoOrden nuevo = EstadoOrden.desde(estado)
                .orElseThrow(() -> new ValidacionException("estado", "Estado no válido. Usa Pendiente, Pagada, Enviada, Entregada o Cancelada."));
        Orden o = buscar(id);
        if (o.getEstado() == nuevo) return OrdenResponse.de(o);
        if (!o.getEstado().puedeCambiarA(nuevo)) {
            throw new ReglaNegocioException("estado", "Una orden " + o.getEstado().getEtiqueta() + " no puede pasar a "
                    + nuevo.getEtiqueta() + ".");
        }
        if (nuevo == EstadoOrden.CANCELADA) {
            reponerStock(o);
        }
        o.setEstado(nuevo);
        return OrdenResponse.de(o);
    }

    /** Solo se eliminan órdenes cerradas (Canceladas o Entregadas), para no perder el control del stock. */
    @Transactional
    public void eliminar(Long id) {
        Orden o = buscar(id);
        if (o.getEstado() != EstadoOrden.CANCELADA && o.getEstado() != EstadoOrden.ENTREGADA) {
            throw new ReglaNegocioException("Solo puedes eliminar órdenes Canceladas o Entregadas. Cancela la orden primero.");
        }
        ordenes.delete(o);
    }

    private void reponerStock(Orden o) {
        Set<String> codigos = o.getItems().stream().map(DetalleOrden::getCodigoProducto).collect(Collectors.toSet());
        Map<String, Producto> porCodigo = productos.findParaActualizarStock(codigos).stream()
                .collect(Collectors.toMap(Producto::getCodigo, Function.identity()));
        o.getItems().forEach(item -> {
            Producto p = porCodigo.get(item.getCodigoProducto());
            if (p != null) p.reponerStock(item.getCantidad()); // si el producto se eliminó, no hay dónde reponer
        });
    }

    private Orden buscar(Long id) {
        return ordenes.findConItems(id).orElseThrow(() -> new RecursoNoEncontradoException("No encontramos la orden " + id + "."));
    }

    private static String clp(BigDecimal monto) {
        NumberFormat f = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL"));
        return "$" + f.format(monto);
    }
}
