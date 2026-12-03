package cl.duoc.levelup.security;

import cl.duoc.levelup.model.Rol;
import cl.duoc.levelup.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Usuario autenticado tal como lo ve Spring Security: correo, hash de la clave y su rol como autoridad. */
public class UsuarioPrincipal implements UserDetails {

    private final Long id;
    private final String correo;
    private final String passwordHash;
    private final Rol rol;

    public UsuarioPrincipal(Usuario u) {
        this.id = u.getId();
        this.correo = u.getCorreo();
        this.passwordHash = u.getPasswordHash();
        this.rol = u.getRol();
    }

    public Long getId() {
        return id;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean esPersonalInterno() {
        return rol.esPersonalInterno();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(rol.autoridad()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return correo;
    }
}
