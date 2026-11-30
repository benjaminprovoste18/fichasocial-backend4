package cl.duoc.fichasocial.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Equivale a PRODUCTO en el modelo de la tienda.
// La llave primaria es el RUT de la persona fallecida (ej: 11111111-1).
@Entity
@Table(name = "ficha")
public class Ficha {

    @Id
    @Column(length = 12)
    private String rut;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Column(name = "fecha_defuncion", nullable = false)
    private LocalDate fechaDefuncion;

    @Column(nullable = false, length = 60)
    private String comuna;

    @ManyToOne(optional = false)
    @JoinColumn(name = "region_id")
    private Region region;

    @Column(name = "estado_civil", nullable = false, length = 30)
    private String estadoCivil;

    // Las listas hijas se guardan y borran junto con la ficha (cascade + orphanRemoval)
    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Familiar> familia = new ArrayList<>();

    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Bien> bienes = new ArrayList<>();

    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Deuda> deudas = new ArrayList<>();

    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Beneficio> beneficios = new ArrayList<>();

    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Documento> documentos = new ArrayList<>();

    // ===== Logica de negocio de la ficha =====

    public long totalBienes() {
        return bienes.stream().mapToLong(Bien::getAvaluo).sum();
    }

    public long totalDeudasPendientes() {
        return deudas.stream()
                .filter(d -> "pendiente".equals(d.getEstado()))
                .mapToLong(Deuda::getMonto)
                .sum();
    }

    public long totalBeneficiosPendientes() {
        return beneficios.stream()
                .filter(b -> "pendiente".equals(b.getEstado()))
                .mapToLong(Beneficio::getMonto)
                .sum();
    }

    // Tiene tramites pendientes si le queda una deuda o un beneficio por cobrar.
    public boolean tienePendientes() {
        return deudas.stream().anyMatch(d -> "pendiente".equals(d.getEstado()))
                || beneficios.stream().anyMatch(b -> "pendiente".equals(b.getEstado()));
    }

    // ===== Metodos para agregar hijos manteniendo la relacion en los dos lados =====

    public void agregarFamiliar(Familiar familiar) {
        familiar.setFicha(this);
        familia.add(familiar);
    }

    public void agregarBien(Bien bien) {
        bien.setFicha(this);
        bienes.add(bien);
    }

    public void agregarDeuda(Deuda deuda) {
        deuda.setFicha(this);
        deudas.add(deuda);
    }

    public void agregarBeneficio(Beneficio beneficio) {
        beneficio.setFicha(this);
        beneficios.add(beneficio);
    }

    public void agregarDocumento(Documento documento) {
        documento.setFicha(this);
        documentos.add(documento);
    }

    public void limpiarListas() {
        familia.clear();
        bienes.clear();
        deudas.clear();
        beneficios.clear();
        documentos.clear();
    }

    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public LocalDate getFechaDefuncion() { return fechaDefuncion; }
    public void setFechaDefuncion(LocalDate fechaDefuncion) { this.fechaDefuncion = fechaDefuncion; }
    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }
    public Region getRegion() { return region; }
    public void setRegion(Region region) { this.region = region; }
    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) { this.estadoCivil = estadoCivil; }
    public List<Familiar> getFamilia() { return familia; }
    public List<Bien> getBienes() { return bienes; }
    public List<Deuda> getDeudas() { return deudas; }
    public List<Beneficio> getBeneficios() { return beneficios; }
    public List<Documento> getDocumentos() { return documentos; }
}
