package cl.duoc.levelup.security;

import cl.duoc.levelup.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Respuestas JSON para 401 (sin sesión o token inválido) y 403 (rol sin permiso). */
@Component
public class RestAuthHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper mapper;

    public RestAuthHandlers(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex) throws IOException {
        Object error = req.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERROR);
        String mensaje = "expirado".equals(error)
                ? "Tu sesión expiró. Renueva el token o inicia sesión nuevamente."
                : "invalido".equals(error)
                ? "El token de acceso no es válido."
                : "Debes iniciar sesión para acceder a este recurso.";
        res.setHeader("WWW-Authenticate", error == null ? "Bearer" : "Bearer error=\"invalid_token\"");
        escribir(req, res, HttpStatus.UNAUTHORIZED, mensaje);
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex) throws IOException {
        escribir(req, res, HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para realizar esta acción.");
    }

    private void escribir(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String mensaje) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(res.getOutputStream(), GlobalExceptionHandler.cuerpo(status, mensaje, req, null));
    }
}
