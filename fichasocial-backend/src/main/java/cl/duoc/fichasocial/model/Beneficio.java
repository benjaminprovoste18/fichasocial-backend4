package cl.duoc.fichasocial.model;

import jakarta.persistence.*;

// Beneficio que la familia puede cobrar. estado: "pendiente" o "cobrado".
@Entity
@Table(name = "beneficio")
public class Beneficio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_rut")
    private Ficha ficha;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false)
    private long monto;

    @Column(nullable = false, length = 20)
    private String estado;

    public Beneficio() {
    }

    public Beneficio(String nombre, long monto, String estado) {
        this.nombre = nombre;
        this.monto = monto;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Ficha getFicha() { return ficha; }
    public void setFicha(Ficha ficha) { this.ficha = ficha; }
    public String getNombre() { return nombre; }
    public long getMonto() { return monto; }
    public String getEstado() { return estado; }
}
