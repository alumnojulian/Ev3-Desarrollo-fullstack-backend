package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.CuponDtos.CuponRequest;
import cl.duoc.levelup.dto.CuponDtos.CuponResponse;
import cl.duoc.levelup.exception.ConflictoException;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.exception.ValidacionException;
import cl.duoc.levelup.model.Cupon;
import cl.duoc.levelup.model.TipoCupon;
import cl.duoc.levelup.repository.CuponRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CuponService {

    private static final String NO_EXISTE = "Ese cupón no existe o ya expiró.";

    private final CuponRepository cupones;

    public CuponService(CuponRepository cupones) {
        this.cupones = cupones;
    }

    /** Consulta pública: el carrito la usa para mostrar el descuento antes de pagar. */
    @Transactional(readOnly = true)
    public CuponResponse obtenerActivo(String codigo) {
        return cupones.findById(normalizar(codigo))
                .filter(Cupon::isActivo)
                .map(CuponResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException(NO_EXISTE));
    }

    /** Usado al pagar: si el cupón no existe o está inactivo, se rechaza la compra con el error en el campo "cupon". */
    @Transactional(readOnly = true)
    public Cupon paraCompra(String codigo) {
        return cupones.findById(normalizar(codigo))
                .filter(Cupon::isActivo)
                .orElseThrow(() -> new ValidacionException("cupon", NO_EXISTE));
    }

    @Transactional(readOnly = true)
    public List<CuponResponse> listar() {
        return cupones.findAll(Sort.by("codigo")).stream().map(CuponResponse::de).toList();
    }

    @Transactional
    public CuponResponse crear(CuponRequest req) {
        String codigo = normalizar(req.codigo());
        if (cupones.existsById(codigo)) throw new ConflictoException("codigo", "Ya existe un cupón con ese código.");
        validar(req);
        Cupon c = new Cupon(codigo, req.tipo(), req.valor(), req.minimo(), req.descripcion().trim());
        c.setActivo(req.activo() == null || req.activo());
        return CuponResponse.de(cupones.save(c));
    }

    @Transactional
    public CuponResponse actualizar(String codigo, CuponRequest req) {
        Cupon c = cupones.findById(normalizar(codigo)).orElseThrow(() -> new RecursoNoEncontradoException(NO_EXISTE));
        validar(req);
        c.setTipo(req.tipo());
        c.setValor(req.valor());
        c.setMinimo(req.minimo());
        c.setDescripcion(req.descripcion().trim());
        if (req.activo() != null) c.setActivo(req.activo());
        return CuponResponse.de(c);
    }

    @Transactional
    public void eliminar(String codigo) {
        Cupon c = cupones.findById(normalizar(codigo)).orElseThrow(() -> new RecursoNoEncontradoException(NO_EXISTE));
        cupones.delete(c);
    }

    private static void validar(CuponRequest req) {
        if (req.tipo() == TipoCupon.PORCENTAJE && req.valor().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new ValidacionException("valor", "Un cupón de porcentaje no puede superar el 100 %.");
        }
    }

    private static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase();
    }
}
