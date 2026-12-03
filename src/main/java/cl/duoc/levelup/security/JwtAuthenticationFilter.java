package cl.duoc.levelup.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lee la cabecera "Authorization: Bearer <jwt>" de cada petición. Si el token es válido y el usuario
 * sigue existiendo, deja la autenticación (con su rol) en el SecurityContext para esa petición.
 * No guarda sesión en el servidor: cada petición se autentica sola (API stateless).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ATRIBUTO_ERROR = "lug.jwt.error";

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarios;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioDetailsService usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String cabecera = req.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = cabecera.substring(7).trim();
            try {
                Claims claims = jwtService.validar(token);
                UsuarioPrincipal principal = usuarios.loadUserByUsername(claims.getSubject());
                var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (ExpiredJwtException e) {
                req.setAttribute(ATRIBUTO_ERROR, "expirado");
            } catch (JwtException | UsernameNotFoundException | IllegalArgumentException e) {
                req.setAttribute(ATRIBUTO_ERROR, "invalido");
            }
        }
        chain.doFilter(req, res);
    }
}
