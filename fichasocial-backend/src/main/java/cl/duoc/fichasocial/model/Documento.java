package cl.duoc.fichasocial.model;

import jakarta.persistence.*;

// Documento del tramite. estado: "emitido", "en trámite" o "pendiente".
@Entity
@Table(name = "documento")
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_rut")
    private Ficha ficha;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 20)
    private String estado;

    public Documento() {
    }

    public Documento(String nombre, String estado) {
        this.nombre = nombre;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Ficha getFicha() { return ficha; }
    public void setFicha(Ficha ficha) { this.ficha = ficha; }
    public String getNombre() { return nombre; }
    public String getEstado() { return estado; }
}
