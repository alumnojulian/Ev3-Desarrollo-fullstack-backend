package cl.duoc.levelup.config;

import cl.duoc.levelup.model.*;
import cl.duoc.levelup.repository.CategoriaRepository;
import cl.duoc.levelup.repository.CuponRepository;
import cl.duoc.levelup.repository.ProductoRepository;
import cl.duoc.levelup.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos iniciales (los mismos del frontend de la Evaluación 2). Solo se cargan si las tablas están vacías,
 * así reiniciar el servidor con MySQL no borra ni duplica nada.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DISTRIBUIDOR = "Level-Up Gamer";

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final CuponRepository cupones;
    private final PasswordEncoder encoder;

    public DataInitializer(CategoriaRepository categorias, ProductoRepository productos, UsuarioRepository usuarios,
                           CuponRepository cupones, PasswordEncoder encoder) {
        this.categorias = categorias;
        this.productos = productos;
        this.usuarios = usuarios;
        this.cupones = cupones;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (categorias.count() == 0) cargarCatalogo();
        if (usuarios.count() == 0) cargarUsuarios();
        if (cupones.count() == 0) cargarCupones();
    }

    private void cargarCatalogo() {
        Map<String, Categoria> cat = new HashMap<>();
        List.of(
                new String[]{"Juegos de Mesa", "img/productos/catan.svg"},
                new String[]{"Accesorios", "img/productos/controlador.svg"},
                new String[]{"Consolas", "img/productos/ps5.svg"},
                new String[]{"Computadores Gamers", "img/productos/pc.svg"},
                new String[]{"Sillas Gamers", "img/productos/silla.svg"},
                new String[]{"Mouse", "img/productos/mouse.svg"},
                new String[]{"Mousepad", "img/productos/mousepad.svg"},
                new String[]{"Poleras Personalizadas", "img/productos/polera.svg"},
                new String[]{"Polerones Gamers Personalizados", "img/productos/poleron.svg"},
                new String[]{"Servicio Técnico", "img/productos/servicio.svg"}
        ).forEach(c -> cat.put(c[0], categorias.save(new Categoria(c[0], c[1]))));

        producto(cat, "JM001", "Juegos de Mesa", "Catan", 29990, 25, 5, "img/productos/catan.svg", "Kosmos / Catan Studio",
                "Un clásico juego de estrategia donde los jugadores compiten por colonizar y expandirse en la isla de Catan. Ideal para 3-4 jugadores y perfecto para noches de juego en familia o con amigos.");
        producto(cat, "JM002", "Juegos de Mesa", "Carcassonne", 24990, 18, 5, "img/productos/carcassonne.svg", "Hans im Glück",
                "Un juego de colocación de fichas donde los jugadores construyen el paisaje alrededor de la fortaleza medieval de Carcassonne. Ideal para 2-5 jugadores y fácil de aprender.");
        producto(cat, "AC001", "Accesorios", "Controlador Inalámbrico Xbox Series X", 59990, 30, 8, "img/productos/controlador.svg", "Microsoft",
                "Ofrece una experiencia de juego cómoda con botones mapeables y una respuesta táctil mejorada. Compatible con consolas Xbox y PC.");
        producto(cat, "AC002", "Accesorios", "Auriculares Gamer HyperX Cloud II", 79990, 22, 6, "img/productos/auriculares.svg", "HyperX",
                "Proporcionan un sonido envolvente de calidad con un micrófono desmontable y almohadillas de espuma viscoelástica para mayor comodidad durante largas sesiones de juego.");
        producto(cat, "CO001", "Consolas", "PlayStation 5", 549990, 4, 5, "img/productos/ps5.svg", "Sony Interactive Entertainment",
                "La consola de última generación de Sony, que ofrece gráficos impresionantes y tiempos de carga ultrarrápidos para una experiencia de juego inmersiva.");
        producto(cat, "CG001", "Computadores Gamers", "PC Gamer ASUS ROG Strix", 1299990, 6, 2, "img/productos/pc.svg", "ASUS (Republic of Gamers)",
                "Un potente equipo diseñado para los gamers más exigentes, equipado con los últimos componentes para ofrecer un rendimiento excepcional en cualquier juego.");
        producto(cat, "SG001", "Sillas Gamers", "Silla Gamer Secretlab Titan", 349990, 9, 3, "img/productos/silla.svg", "Secretlab",
                "Diseñada para el máximo confort, esta silla ofrece un soporte ergonómico y personalización ajustable para sesiones de juego prolongadas.");
        producto(cat, "MS001", "Mouse", "Mouse Gamer Logitech G502 HERO", 49990, 40, 10, "img/productos/mouse.svg", "Logitech",
                "Con sensor de alta precisión y botones personalizables, este mouse es ideal para gamers que buscan un control preciso y personalización.");
        producto(cat, "MP001", "Mousepad", "Mousepad Razer Goliathus Extended Chroma", 29990, 35, 8, "img/productos/mousepad.svg", "Razer",
                "Ofrece un área de juego amplia con iluminación RGB personalizable, asegurando una superficie suave y uniforme para el movimiento del mouse.");
        producto(cat, "PP001", "Poleras Personalizadas", "Polera Gamer Personalizada 'Level-Up'", 14990, 60, 12, "img/productos/polera.svg", "Level-Up Gamer (producción propia)",
                "Una camiseta cómoda y estilizada, con la posibilidad de personalizarla con tu gamer tag o diseño favorito.");
        producto(cat, "PP002", "Polerones Gamers Personalizados", "Polerón Gamer Personalizado 'Level-Up'", 34990, 28, 6, "img/productos/poleron.svg", "Level-Up Gamer (producción propia)",
                "Polerón con capucha y bolsillo canguro, con la posibilidad de estampar tu gamer tag o diseño favorito.");
        producto(cat, "ST001", "Servicio Técnico", "Servicio Técnico: diagnóstico de consola o PC", 19990, 15, 3, "img/productos/servicio.svg", "Level-Up Gamer",
                "Diagnóstico completo de tu consola o computador gamer: revisión de hardware, temperaturas y software, con informe de los problemas encontrados. Se coordina por WhatsApp.");
        log.info("Catálogo inicial cargado: {} categorías y {} productos", categorias.count(), productos.count());
    }

    private void producto(Map<String, Categoria> cat, String codigo, String categoria, String nombre, long precio, int stock,
                          int stockCritico, String imagen, String fabricante, String descripcion) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setCategoria(cat.get(categoria));
        p.setNombre(nombre);
        p.setPrecio(BigDecimal.valueOf(precio));
        p.setStock(stock);
        p.setStockCritico(stockCritico);
        p.setImagen(imagen);
        p.setFabricante(fabricante);
        p.setDistribuidor(DISTRIBUIDOR);
        p.setDescripcion(descripcion);
        productos.save(p);
    }

    private void cargarUsuarios() {
        usuario("111111111", "Ana", "Administradora Level-Up", "admin@duoc.cl", "admin123", "1990-05-10", Rol.ADMINISTRADOR, "LUPADMIN", true);
        usuario("222222222", "Vicente", "Vendedor Level-Up", "vendedor@duoc.cl", "vend123", "1995-08-22", Rol.VENDEDOR, "LUPVENDE", true);
        usuario("123456785", "Camila", "Cliente Demo", "cliente@gmail.com", "cliente1", "2000-03-14", Rol.CLIENTE, "LUPCAMIL", false);
        usuario("201234565", "Diego", "Alumno Duoc", "alumno@duoc.cl", "duoc1234", "2003-11-02", Rol.CLIENTE, "LUPDIEGO", true);
        log.info("Usuarios de demostración cargados (contraseñas guardadas con BCrypt)");
    }

    private void usuario(String run, String nombre, String apellidos, String correo, String clave, String nacimiento,
                         Rol rol, String codigoReferido, boolean duoc) {
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(clave));
        u.setFechaNacimiento(LocalDate.parse(nacimiento));
        u.setTelefono("");
        u.setRol(rol);
        u.setRegion("Región Metropolitana de Santiago");
        u.setComuna("Santiago");
        u.setDireccion("Av. Libertador Bernardo O'Higgins 1234");
        u.setPuntos(0);
        u.setCodigoReferido(codigoReferido);
        u.setReferidoPor("");
        u.setDescuentoDuoc(duoc);
        usuarios.save(u);
    }

    private void cargarCupones() {
        cupones.save(new Cupon("LEVELUP10", TipoCupon.PORCENTAJE, BigDecimal.TEN, null, "10 % de descuento"));
        cupones.save(new Cupon("GAMER5000", TipoCupon.MONTO, BigDecimal.valueOf(5000), BigDecimal.valueOf(50000),
                "$5.000 de descuento en compras desde $50.000"));
    }
}
