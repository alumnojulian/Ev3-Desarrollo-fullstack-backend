package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.AuthDtos.RegistroRequest;
import cl.duoc.levelup.dto.AuthDtos.RegistroResponse;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioRequest;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.levelup.exception.ConflictoException;
import cl.duoc.levelup.exception.RecursoNoEncontradoException;
import cl.duoc.levelup.exception.ReglaNegocioException;
import cl.duoc.levelup.exception.ValidacionException;
import cl.duoc.levelup.model.Rol;
import cl.duoc.levelup.model.Usuario;
import cl.duoc.levelup.repository.OrdenRepository;
import cl.duoc.levelup.repository.UsuarioRepository;
import cl.duoc.levelup.security.RefreshTokenService;
import cl.duoc.levelup.security.UsuarioPrincipal;
import cl.duoc.levelup.validation.CorreoPermitidoValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;

/**
 * Reglas de negocio de usuarios:
 *  - RUN y correo únicos; contraseña guardada con BCrypt.
 *  - Correo Duoc → 20 % de descuento de por vida.
 *  - Registro solo para mayores de 18; código de referido válido suma 100 puntos al referente.
 *  - No se puede eliminar la propia cuenta ni dejar el sistema sin Administrador.
 */
@Service
public class UsuarioService {

    public static final int PUNTOS_POR_REFERIDO = 100;
    private static final String LETRAS_REFERIDO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final UsuarioRepository usuarios;
    private final OrdenRepository ordenes;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder encoder;
    private final SecureRandom aleatorio = new SecureRandom();

    public UsuarioService(UsuarioRepository usuarios, OrdenRepository ordenes, RefreshTokenService refreshTokens, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.ordenes = ordenes;
        this.refreshTokens = refreshTokens;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(String q, String tipo) {
        String texto = q == null ? "" : q.trim().toLowerCase();
        Rol rol = tipo == null || tipo.isBlank() ? null : Rol.desde(tipo)
                .orElseThrow(() -> new ValidacionException("tipo", "Tipo de usuario no válido."));
        return usuarios.findAll().stream()
                .filter(u -> rol == null || u.getRol() == rol)
                .filter(u -> texto.isEmpty() || (u.getRun() + " " + u.nombreCompleto() + " " + u.getCorreo()).toLowerCase().contains(texto))
                .sorted(Comparator.comparing(Usuario::getRol).thenComparing(Usuario::getNombre))
                .map(UsuarioResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(String run) {
        return UsuarioResponse.de(buscar(run));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(Long id) {
        return usuarios.findById(id).map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("Tu cuenta ya no existe."));
    }

    /** Alta hecha por el Administrador (puede elegir el rol). */
    @Transactional
    public UsuarioResponse crear(UsuarioRequest req) {
        if (req.password() == null || req.password().isBlank()) {
            throw new ValidacionException("password", "La contraseña es obligatoria.");
        }
        Usuario u = nuevoUsuario(req.run(), req.correo(), req.password());
        aplicarDatos(u, req.nombre(), req.apellidos(), req.fechaNacimiento(), req.telefono(), req.region(), req.comuna(), req.direccion());
        u.setRol(rolDesde(req.tipo()));
        return UsuarioResponse.de(usuarios.save(u));
    }

    /** Registro público: siempre crea un Cliente. */
    @Transactional
    public RegistroResponse registrarCliente(RegistroRequest req) {
        if (Period.between(req.fechaNacimiento(), LocalDate.now()).getYears() < 18) {
            throw new ValidacionException("fechaNacimiento", "Debes tener al menos 18 años para registrarte.");
        }
        Usuario referente = null;
        String codigo = req.referido() == null ? "" : req.referido().trim().toUpperCase();
        if (!codigo.isEmpty()) {
            referente = usuarios.findByCodigoReferido(codigo).orElseThrow(() ->
                    new ValidacionException("referido", "No encontramos ese código de referido. Revísalo o déjalo vacío."));
        }
        Usuario u = nuevoUsuario(req.run(), req.correo(), req.password());
        aplicarDatos(u, req.nombre(), req.apellidos(), req.fechaNacimiento(), req.telefono(), req.region(), req.comuna(), req.direccion());
        u.setRol(Rol.CLIENTE);

        String mensaje = null;
        if (referente != null) {
            referente.sumarPuntos(PUNTOS_POR_REFERIDO);
            u.setReferidoPor(codigo);
            mensaje = "Tu referente ganó " + PUNTOS_POR_REFERIDO + " puntos LevelUp gracias a ti.";
        }
        return new RegistroResponse(UsuarioResponse.de(usuarios.save(u)), mensaje);
    }

    @Transactional
    public UsuarioResponse actualizar(String run, UsuarioRequest req) {
        Usuario u = buscar(run);
        String correo = normalizarCorreo(req.correo());
        if (!correo.equalsIgnoreCase(u.getCorreo()) && usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("correo", "Ya existe un usuario registrado con ese correo.");
        }
        Rol nuevoRol = rolDesde(req.tipo());
        if (u.getRol() == Rol.ADMINISTRADOR && nuevoRol != Rol.ADMINISTRADOR && usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("tipo", "Debe existir al menos un Administrador.");
        }
        u.setCorreo(correo);
        u.setDescuentoDuoc(CorreoPermitidoValidator.esCorreoDuoc(correo));
        aplicarDatos(u, req.nombre(), req.apellidos(), req.fechaNacimiento(), req.telefono(), req.region(), req.comuna(), req.direccion());
        u.setRol(nuevoRol);
        if (req.password() != null && !req.password().isBlank()) {
            u.setPasswordHash(encoder.encode(req.password()));
            refreshTokens.revocarTodos(u.getId()); // al cambiar la clave se cierran sus sesiones abiertas
        }
        return UsuarioResponse.de(u);
    }

    @Transactional
    public void eliminar(String run, UsuarioPrincipal actor) {
        Usuario u = buscar(run);
        if (u.getId().equals(actor.getId())) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta mientras tienes la sesión abierta.");
        }
        if (u.getRol() == Rol.ADMINISTRADOR && usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("Debe existir al menos un Administrador.");
        }
        refreshTokens.eliminarDeUsuario(u.getId());
        ordenes.desvincularUsuario(u.getId()); // las órdenes se conservan con el nombre y correo del cliente
        usuarios.delete(u);
    }

    // ---------- auxiliares ----------

    private Usuario buscar(String run) {
        String r = run == null ? "" : run.trim().toUpperCase();
        return usuarios.findByRun(r).orElseThrow(() -> new RecursoNoEncontradoException("No encontramos un usuario con RUN " + r + "."));
    }

    private Usuario nuevoUsuario(String run, String correoBruto, String password) {
        String r = run.trim().toUpperCase();
        String correo = normalizarCorreo(correoBruto);
        if (usuarios.existsByRun(r)) throw new ConflictoException("run", "Ya existe un usuario con ese RUN.");
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw new ConflictoException("correo", "Ya existe un usuario registrado con ese correo.");
        Usuario u = new Usuario();
        u.setRun(r);
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(password));
        u.setDescuentoDuoc(CorreoPermitidoValidator.esCorreoDuoc(correo));
        u.setCodigoReferido(generarCodigoReferido());
        u.setPuntos(0);
        return u;
    }

    private static void aplicarDatos(Usuario u, String nombre, String apellidos, LocalDate nacimiento, String telefono,
                                     String region, String comuna, String direccion) {
        u.setNombre(nombre.trim());
        u.setApellidos(apellidos.trim());
        u.setFechaNacimiento(nacimiento);
        u.setTelefono(telefono == null ? "" : telefono.trim());
        u.setRegion(region.trim());
        u.setComuna(comuna.trim());
        u.setDireccion(direccion.trim());
    }

    private static Rol rolDesde(String tipo) {
        return Rol.desde(tipo).orElseThrow(() -> new ValidacionException("tipo", "Selecciona el tipo de usuario."));
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase();
    }

    /** LUP + 5 caracteres sin letras ambiguas (sin I, O, 0 ni 1), único en la base de datos. */
    String generarCodigoReferido() {
        String codigo;
        do {
            StringBuilder sb = new StringBuilder("LUP");
            for (int i = 0; i < 5; i++) sb.append(LETRAS_REFERIDO.charAt(aleatorio.nextInt(LETRAS_REFERIDO.length())));
            codigo = sb.toString();
        } while (usuarios.existsByCodigoReferido(codigo));
        return codigo;
    }
}
