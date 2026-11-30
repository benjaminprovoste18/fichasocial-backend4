package cl.duoc.fichasocial.model;

import jakarta.persistence.*;

// Integrante del grupo familiar de la persona fallecida.
@Entity
@Table(name = "familiar")
public class Familiar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ficha_rut")
    private Ficha ficha;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String parentesco;

    public Familiar() {
    }

    public Familiar(String nombre, String parentesco) {
        this.nombre = nombre;
        this.parentesco = parentesco;
    }

    public Long getId() { return id; }
    public Ficha getFicha() { return ficha; }
    public void setFicha(Ficha ficha) { this.ficha = ficha; }
    public String getNombre() { return nombre; }
    public String getParentesco() { return parentesco; }
}
