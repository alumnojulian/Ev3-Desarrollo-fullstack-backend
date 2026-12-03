package cl.duoc.levelup.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Correo suscrito al newsletter. */
@Entity
@Table(name = "suscripciones_newsletter")
public class SuscripcionNewsletter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String correo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public SuscripcionNewsletter() {
    }

    public SuscripcionNewsletter(String correo) {
        this.correo = correo;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCorreo() { return correo; }
    public LocalDateTime getFecha() { return fecha; }
}
