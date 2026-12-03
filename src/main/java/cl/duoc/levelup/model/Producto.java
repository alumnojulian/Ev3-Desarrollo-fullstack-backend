package cl.duoc.levelup.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Producto del catálogo. La imagen subida por el administrador se guarda aparte (ProductoImagen)
 * para que el listado del catálogo no cargue los bytes de cada imagen.
 */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @Column(length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private int stock;

    @Column(name = "stock_critico")
    private Integer stockCritico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(length = 100)
    private String fabricante;

    @Column(length = 100)
    private String distribuidor;

    /** Ruta de una imagen estática del frontend (img/productos/...). Si hay imagen subida, tiene prioridad. */
    @Column(length = 200)
    private String imagen;

    @Column(name = "tiene_imagen_propia", nullable = false)
    private boolean tieneImagenPropia;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @PrePersist
    @PreUpdate
    public void marcarActualizacion() {
        actualizadoEn = LocalDateTime.now();
    }

    /** "agotado" si no hay stock, "critico" si el stock es igual o menor al crítico, "ok" en otro caso. */
    public String estadoStock() {
        if (stock <= 0) return "agotado";
        if (stockCritico != null && stock <= stockCritico) return "critico";
        return "ok";
    }

    public void descontarStock(int cantidad) {
        if (cantidad > stock) {
            throw new IllegalStateException("Stock insuficiente para " + codigo);
        }
        stock -= cantidad;
    }

    public void reponerStock(int cantidad) {
        stock += cantidad;
    }

    // --- getters y setters ---
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public Integer getStockCritico() { return stockCritico; }
    public void setStockCritico(Integer stockCritico) { this.stockCritico = stockCritico; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public String getFabricante() { return fabricante; }
    public void setFabricante(String fabricante) { this.fabricante = fabricante; }
    public String getDistribuidor() { return distribuidor; }
    public void setDistribuidor(String distribuidor) { this.distribuidor = distribuidor; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public boolean isTieneImagenPropia() { return tieneImagenPropia; }
    public void setTieneImagenPropia(boolean tieneImagenPropia) { this.tieneImagenPropia = tieneImagenPropia; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
