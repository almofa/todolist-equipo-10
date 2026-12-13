package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "subtareas")
public class Subtarea implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean completada = false;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tarea_id", nullable = false)
    private Tarea tarea;

    public Subtarea() {}

    public Subtarea(Tarea tarea, String titulo) {
        this.titulo = titulo;
        setTarea(tarea);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public boolean isCompletada() { return completada; }
    public void setCompletada(boolean completada) { this.completada = completada; }

    public Tarea getTarea() { return tarea; }
    public void setTarea(Tarea tarea) {
        this.tarea = tarea;
        if (tarea != null && !tarea.getSubtareas().contains(this)) {
            tarea.getSubtareas().add(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Subtarea)) return false;
        Subtarea subtarea = (Subtarea) o;
        return id != null && Objects.equals(id, subtarea.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }
}