package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Tarea que pertenece a un equipo y que ven todos sus miembros.
// Se guarda en su propia tabla para no mezclarse con las tareas personales.
@Entity
@Table(name = "tareas_equipo")
public class TareaEquipo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private String titulo;

    private boolean completada = false;

    // Columna del tablero del equipo: PENDIENTE, EN_CURSO o HECHA (historia 009)
    @NotNull
    @Column(nullable = false, columnDefinition = "varchar(255) default 'PENDIENTE'")
    private String estado = "PENDIENTE";

    @NotNull
    @ManyToOne
    @JoinColumn(name = "equipo_id")
    private Equipo equipo;

    // Miembro del equipo que creó la tarea
    @NotNull
    @ManyToOne
    @JoinColumn(name = "creador_id")
    private Usuario creador;

    // Miembro al que el líder ha asignado la tarea (null si está sin asignar)
    @ManyToOne
    @JoinColumn(name = "asignado_id")
    private Usuario asignado;

    // Comentarios de la tarea (historia 010). Al borrar la tarea se borran también sus comentarios.
    @OneToMany(mappedBy = "tarea", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<ComentarioTareaEquipo> comentarios = new ArrayList<>();

    // Constructor vacío necesario para JPA/Hibernate
    public TareaEquipo() {}

    public TareaEquipo(Equipo equipo, Usuario creador, String titulo) {
        this.equipo = equipo;
        this.creador = creador;
        this.titulo = titulo;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public boolean isCompletada() { return completada; }
    public void setCompletada(boolean completada) { this.completada = completada; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Equipo getEquipo() { return equipo; }
    public void setEquipo(Equipo equipo) { this.equipo = equipo; }
    public Usuario getCreador() { return creador; }
    public void setCreador(Usuario creador) { this.creador = creador; }
    public Usuario getAsignado() { return asignado; }
    public List<ComentarioTareaEquipo> getComentarios() { return comentarios; }
    public void setAsignado(Usuario asignado) { this.asignado = asignado; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TareaEquipo that = (TareaEquipo) o;
        if (id != null && that.id != null) return Objects.equals(id, that.id);
        return Objects.equals(titulo, that.titulo) && Objects.equals(equipo, that.equipo);
    }

    @Override
    public int hashCode() {
        // Constante por clase: no cambia aunque se modifique el título
        // ni cuando la tarea recibe su id al guardarse, así que es
        // coherente con equals en cualquier Set o HashMap
        return getClass().hashCode();
    }
}
