package cl.duoc.levelup.model;

import jakarta.persistence.*;

/** Imagen subida para un producto (máx. 300 KB). Comparte la clave con el producto. */
@Entity
@Table(name = "producto_imagenes")
public class ProductoImagen {

    @Id
    @Column(name = "producto_codigo", length = 20)
    private String productoCodigo;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] datos;

    @Column(name = "tipo_contenido", nullable = false, length = 50)
    private String tipoContenido;

    public ProductoImagen() {
    }

    public ProductoImagen(String productoCodigo, byte[] datos, String tipoContenido) {
        this.productoCodigo = productoCodigo;
        this.datos = datos;
        this.tipoContenido = tipoContenido;
    }

    public String getProductoCodigo() { return productoCodigo; }
    public byte[] getDatos() { return datos; }
    public void setDatos(byte[] datos) { this.datos = datos; }
    public String getTipoContenido() { return tipoContenido; }
    public void setTipoContenido(String tipoContenido) { this.tipoContenido = tipoContenido; }
}
