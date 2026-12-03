package cl.duoc.levelup.config;

import cl.duoc.levelup.security.JwtAuthenticationFilter;
import cl.duoc.levelup.security.JwtService;
import cl.duoc.levelup.security.RestAuthHandlers;
import cl.duoc.levelup.security.UsuarioDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Seguridad de la API:
 *  1. Stateless: no hay sesión en el servidor; cada petición trae su JWT.
 *  2. Reglas por URL y método (abajo) + @PreAuthorize en cada servicio REST (defensa en profundidad).
 *  3. CORS solo para los orígenes del frontend configurados.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRADOR";
    private static final String VENDEDOR = "VENDEDOR";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, UsuarioDetailsService usuarios,
                                           RestAuthHandlers handlers) throws Exception {
        http
                // Sin cookies de sesión ni formularios: el JWT viaja en la cabecera Authorization,
                // por eso no aplica CSRF. La cookie del refresh token usa SameSite=Strict y Path restringido.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin())) // permite la consola H2 (perfil h2)
                .exceptionHandling(e -> e.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
                .authorizeHttpRequests(auth -> auth
                        // Documentación y utilidades
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/h2-console/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Autenticación pública
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/registro",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        // Tienda pública (visitantes)
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos/**", "/api/v1/categorias/**", "/api/v1/cupones/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/contacto", "/api/v1/newsletter").permitAll()
                        // Catálogo: solo el Administrador lo modifica
                        .requestMatchers(HttpMethod.POST, "/api/v1/productos/**", "/api/v1/categorias/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/productos/**", "/api/v1/categorias/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/productos/**", "/api/v1/categorias/**").hasRole(ADMIN)
                        // Mantenedores exclusivos del Administrador
                        .requestMatchers("/api/v1/usuarios/**", "/api/v1/cupones/**", "/api/v1/newsletter/**").hasRole(ADMIN)
                        // Panel (Administrador y Vendedor)
                        .requestMatchers("/api/v1/reportes/**").hasAnyRole(ADMIN, VENDEDOR)
                        // El resto (órdenes, perfil, mensajes) exige sesión; el rol se revisa con @PreAuthorize
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarios), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** BCrypt con sal aleatoria: el hash de "admin123" es distinto cada vez y no se puede revertir. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(props.cors().allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "If-None-Match"));
        cors.setExposedHeaders(List.of("ETag", "Retry-After"));
        cors.setAllowCredentials(true); // necesario para que viaje la cookie del refresh token
        cors.setMaxAge(3600L);          // el navegador recuerda el preflight por 1 hora
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
