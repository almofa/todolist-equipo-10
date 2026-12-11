package madstodolist.model;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDateTime;

@Entity
@Table(name = "tareas")
public class Tarea implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private String titulo;

    private boolean completada = false;

    @NotNull
    @Column(nullable = false)
    private String prioridad = "MEDIA";

    @NotNull
    @Column(nullable = false, columnDefinition = "varchar(255) default 'MEDIA'")
    private String dificultad = "MEDIA";

    @Column(nullable = false, columnDefinition = "integer default 0")
    private Integer progreso = 0;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean eliminada = false;

    @Column(name = "fecha_eliminacion")
    private LocalDateTime fechaEliminacion;


    @NotNull
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(mappedBy = "tarea", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Subtarea> subtareas = new ArrayList<>();

    // Relación N:M con Etiqueta. La tarea es la propietaria de la tabla intermedia.
    @ManyToMany
    @JoinTable(name = "tarea_etiqueta",
            joinColumns = @JoinColumn(name = "tarea_id"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id"))
    private Set<Etiqueta> etiquetas = new HashSet<>();

    public Tarea() {}

    public Tarea(Usuario usuario, String titulo) {
        this.titulo = titulo;
        this.fechaInicio = LocalDate.now();

        setUsuario(usuario);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public boolean isCompletada() {
        return completada;
    }

    public void setCompletada(boolean completada) {
        this.completada = completada;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public String getDificultad() {
        return dificultad;
    }

    public void setDificultad(String dificultad) {
        this.dificultad = dificultad;
    }

    public Integer getProgreso() {
        return progreso;
    }

    public void setProgreso(Integer progreso) {
        if (progreso == null || progreso < 0) {
            this.progreso = 0;
        } else if (progreso > 100) {
            this.progreso = 100;
        } else {
            this.progreso = progreso;
        }
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    // Una tarea está vencida si su fecha de fin es anterior a hoy y todavía no está completada
    public boolean isVencida(LocalDate hoy) {
        return fechaFin != null && fechaFin.isBefore(hoy) && !completada;
    }


    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        if (this.usuario != usuario) {
            this.usuario = usuario;
            usuario.addTarea(this);
        }
    }

    public List<Subtarea> getSubtareas() {
        return subtareas;
    }

    public void setSubtareas(List<Subtarea> subtareas) {
        this.subtareas = subtareas;
    }

    public Set<Etiqueta> getEtiquetas() {
        return etiquetas;
    }

    public boolean isEliminada() {
        return eliminada;
    }

    public void setEliminada(boolean eliminada) {
        this.eliminada = eliminada;
    }

    public java.time.LocalDateTime getFechaEliminacion() {
        return fechaEliminacion;
    }

    public void setFechaEliminacion(java.time.LocalDateTime fechaEliminacion) {
        this.fechaEliminacion = fechaEliminacion;
    }
    // Método helper para añadir una etiqueta y mantener la relación inversa
    public void addEtiqueta(Etiqueta etiqueta) {
        if (etiquetas.add(etiqueta)) {
            etiqueta.getTareas().add(this);
        }
    }

    // Método helper para quitar una etiqueta y mantener la relación inversa
    public void removeEtiqueta(Etiqueta etiqueta) {
        if (etiquetas.remove(etiqueta)) {
            etiqueta.getTareas().remove(this);
        }
    }



    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tarea tarea = (Tarea) o;
        if (id != null && tarea.id != null) {
            return Objects.equals(id, tarea.id);
        }
        return titulo.equals(tarea.titulo) && usuario.equals(tarea.usuario);
    }

    @Override
    public int hashCode() {
        return Objects.hash(titulo, usuario);
    }
}