package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

// Comentario que escribe un miembro del equipo en una tarea del equipo (historia 010)
@Entity
@Table(name = "comentarios_tarea_equipo")
public class ComentarioTareaEquipo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(length = 500)
    private String texto;

    @NotNull
    private LocalDateTime fecha;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tarea_id")
    private TareaEquipo tarea;

    // Constructor vacío necesario para JPA/Hibernate
    public ComentarioTareaEquipo() {}

    public ComentarioTareaEquipo(TareaEquipo tarea, Usuario autor, String texto, LocalDateTime fecha) {
        this.tarea = tarea;
        this.autor = autor;
        this.texto = texto;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario autor) { this.autor = autor; }
    public TareaEquipo getTarea() { return tarea; }
    public void setTarea(TareaEquipo tarea) { this.tarea = tarea; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ComentarioTareaEquipo that = (ComentarioTareaEquipo) o;
        if (id != null && that.id != null) return Objects.equals(id, that.id);
        return Objects.equals(texto, that.texto) && Objects.equals(fecha, that.fecha) && Objects.equals(tarea, that.tarea);
    }

    @Override
    public int hashCode() {
        // Constante por clase, coherente con equals (igual que en TareaEquipo)
        return getClass().hashCode();
    }
}
