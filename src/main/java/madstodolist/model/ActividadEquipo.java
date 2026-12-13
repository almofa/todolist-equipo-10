package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

// Entrada de la actividad reciente de un equipo (historia 011).
// Guarda la descripción como texto (con el título de la tarea) para que se siga viendo
// aunque la tarea se borre después.
@Entity
@Table(name = "actividades_equipo")
public class ActividadEquipo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Sin el nombre del autor, por ejemplo: completó la tarea «Diseñar el login»
    @NotNull
    @Column(length = 600)
    private String descripcion;

    @NotNull
    private LocalDateTime fecha;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "equipo_id")
    private Equipo equipo;

    // Constructor vacío necesario para JPA/Hibernate
    public ActividadEquipo() {}

    public ActividadEquipo(Equipo equipo, Usuario autor, String descripcion, LocalDateTime fecha) {
        this.equipo = equipo;
        this.autor = autor;
        this.descripcion = descripcion;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario autor) { this.autor = autor; }
    public Equipo getEquipo() { return equipo; }
    public void setEquipo(Equipo equipo) { this.equipo = equipo; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ActividadEquipo that = (ActividadEquipo) o;
        if (id != null && that.id != null) return Objects.equals(id, that.id);
        return Objects.equals(descripcion, that.descripcion) && Objects.equals(fecha, that.fecha) && Objects.equals(equipo, that.equipo);
    }

    @Override
    public int hashCode() {
        // Constante por clase, coherente con equals (igual que en TareaEquipo)
        return getClass().hashCode();
    }
}
