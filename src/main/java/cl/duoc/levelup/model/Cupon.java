package cl.duoc.levelup.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** Cupón de descuento (LEVELUP10, GAMER5000, ...). */
@Entity
@Table(name = "cupones")
public class Cupon {

    @Id
    @Column(length = 15)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoCupon tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    /** Compra mínima para poder usarlo (opcional). */
    @Column(precision = 12, scale = 2)
    private BigDecimal minimo;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(nullable = false)
    private boolean activo = true;

    public Cupon() {
    }

    public Cupon(String codigo, TipoCupon tipo, BigDecimal valor, BigDecimal minimo, String descripcion) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.valor = valor;
        this.minimo = minimo;
        this.descripcion = descripcion;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public TipoCupon getTipo() { return tipo; }
    public void setTipo(TipoCupon tipo) { this.tipo = tipo; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public BigDecimal getMinimo() { return minimo; }
    public void setMinimo(BigDecimal minimo) { this.minimo = minimo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
