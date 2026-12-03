package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.AuthDtos.AuthResponse;
import cl.duoc.levelup.dto.AuthDtos.LoginRequest;
import cl.duoc.levelup.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.levelup.model.Usuario;
import cl.duoc.levelup.repository.UsuarioRepository;
import cl.duoc.levelup.security.IntentosLoginService;
import cl.duoc.levelup.security.JwtService;
import cl.duoc.levelup.security.RefreshTokenService;
import cl.duoc.levelup.security.UsuarioPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Flujo de autenticación:
 *  login    → verifica correo/clave (BCrypt) y entrega access token (JWT, 15 min) + refresh token (cookie, 7 días).
 *  renovar  → cambia el refresh token por uno nuevo (rotación) y entrega un access token nuevo.
 *  logout   → revoca el refresh token en la base de datos.
 */
@Service
public class AuthService {

    /** Sesión recién emitida: la respuesta JSON y el refresh token que el controlador pone en la cookie. */
    public record SesionEmitida(AuthResponse respuesta, String refreshToken) {
    }

    private final AuthenticationManager authManager;
    private final UsuarioRepository usuarios;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final IntentosLoginService intentos;

    public AuthService(AuthenticationManager authManager, UsuarioRepository usuarios, JwtService jwt,
                       RefreshTokenService refreshTokens, IntentosLoginService intentos) {
        this.authManager = authManager;
        this.usuarios = usuarios;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.intentos = intentos;
    }

    public SesionEmitida login(LoginRequest req) {
        String correo = req.correo().trim().toLowerCase();
        intentos.verificar(correo);
        Authentication auth;
        try {
            auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(correo, req.password()));
        } catch (BadCredentialsException e) {
            intentos.registrarFallo(correo);
            throw e;
        }
        intentos.limpiar(correo);
        UsuarioPrincipal principal = (UsuarioPrincipal) auth.getPrincipal();
        Usuario usuario = usuarios.findById(principal.getId()).orElseThrow(() -> new BadCredentialsException("sin usuario"));
        return emitir(usuario, refreshTokens.emitir(usuario));
    }

    /** No es @Transactional a propósito: si el token fue reutilizado, la revocación debe quedar guardada. */
    public SesionEmitida renovar(String refreshToken) {
        RefreshTokenService.Rotacion rotacion = refreshTokens.rotar(refreshToken);
        return emitir(rotacion.usuario(), rotacion.nuevoToken());
    }

    public void logout(String refreshToken) {
        refreshTokens.revocar(refreshToken);
    }

    private SesionEmitida emitir(Usuario usuario, String refreshToken) {
        AuthResponse respuesta = new AuthResponse(jwt.generarAccessToken(usuario), "Bearer", jwt.segundosDeVida(),
                UsuarioResponse.de(usuario));
        return new SesionEmitida(respuesta, refreshToken);
    }
}
