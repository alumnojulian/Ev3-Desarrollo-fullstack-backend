package cl.duoc.levelup.model;

import jakarta.persistence.*;

/** Categoría del catálogo. Guarda la imagen que se usa cuando un producto no trae una propia. */
@Entity
@Table(name = "categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @Column(name = "imagen_por_defecto", length = 200)
    private String imagenPorDefecto;

    public Categoria() {
    }

    public Categoria(String nombre, String imagenPorDefecto) {
        this.nombre = nombre;
        this.imagenPorDefecto = imagenPorDefecto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getImagenPorDefecto() { return imagenPorDefecto; }
    public void setImagenPorDefecto(String imagenPorDefecto) { this.imagenPorDefecto = imagenPorDefecto; }
}
