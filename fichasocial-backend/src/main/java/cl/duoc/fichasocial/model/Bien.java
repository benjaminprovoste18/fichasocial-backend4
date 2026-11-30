package cl.duoc.fichasocial.model;

import jakarta.persistence.*;

// Bien que dejo la persona (casa, vehiculo, cuenta de ahorro...).
@Entity
@Table(name = "bien")
public class Bien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_rut")
    private Ficha ficha;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(nullable = false)
    private long avaluo;

    public Bien() {
    }

    public Bien(String tipo, String descripcion, long avaluo) {
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.avaluo = avaluo;
    }

    public Long getId() { return id; }
    public Ficha getFicha() { return ficha; }
    public void setFicha(Ficha ficha) { this.ficha = ficha; }
    public String getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public long getAvaluo() { return avaluo; }
}
