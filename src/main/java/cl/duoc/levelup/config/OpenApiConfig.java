package cl.duoc.levelup.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Documentación OpenAPI 3 que muestra Swagger UI en /swagger-ui.html */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI levelUpOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Level-Up Gamer API")
                        .version("v1")
                        .description("""
                                API REST de la tienda online Level-Up Gamer (DSY1104 Desarrollo Fullstack II, DUOC UC).

                                **Cómo probar endpoints protegidos:**
                                1. Ejecuta `POST /api/v1/auth/login` con `admin@duoc.cl` / `admin123` (botón *Try it out*).
                                2. Copia el valor de `accessToken` de la respuesta.
                                3. Presiona **Authorize** (arriba a la derecha), pega el token y confirma.

                                **Roles:** Administrador (todo), Vendedor (panel: productos en lectura y órdenes), Cliente (comprar y ver sus pedidos).
                                Los errores siempre responden JSON con `mensaje` y, si corresponde, `errores` por campo.""")
                        .contact(new Contact().name("Level-Up Gamer").email("soporte@levelupgamer.cl")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token obtenido en /api/v1/auth/login (dura 15 minutos)")))
                .tags(List.of(
                        new Tag().name("Autenticación").description("Login, registro, renovación (refresh) y cierre de sesión con JWT"),
                        new Tag().name("Productos").description("Catálogo: lectura pública, escritura solo Administrador"),
                        new Tag().name("Categorías").description("Categorías del catálogo"),
                        new Tag().name("Órdenes").description("Compras: crear (cualquier usuario con sesión), gestionar (Administrador y Vendedor)"),
                        new Tag().name("Usuarios").description("Mantenedor de usuarios (solo Administrador)"),
                        new Tag().name("Cupones").description("Cupones de descuento"),
                        new Tag().name("Contacto").description("Mensajes del formulario de contacto"),
                        new Tag().name("Newsletter").description("Suscripciones al newsletter"),
                        new Tag().name("Reportes").description("Indicadores del panel de administración")));
    }
}
