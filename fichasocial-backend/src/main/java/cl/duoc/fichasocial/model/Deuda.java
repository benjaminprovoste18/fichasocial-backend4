package cl.duoc.fichasocial.model;

import jakarta.persistence.*;

// Deuda de la persona. estado: "pendiente" o "pagada".
@Entity
@Table(name = "deuda")
public class Deuda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_rut")
    private Ficha ficha;

    @Column(nullable = false, length = 120)
    private String institucion;

    @Column(nullable = false)
    private long monto;

    @Column(nullable = false, length = 20)
    private String estado;

    public Deuda() {
    }

    public Deuda(String institucion, long monto, String estado) {
        this.institucion = institucion;
        this.monto = monto;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Ficha getFicha() { return ficha; }
    public void setFicha(Ficha ficha) { this.ficha = ficha; }
    public String getInstitucion() { return institucion; }
    public long getMonto() { return monto; }
    public String getEstado() { return estado; }
}
