package madstodolist.model;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "equipos")
public class Equipo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String descripcion;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "equipo_usuario",
            joinColumns = @JoinColumn(name = "fk_equipo"),
            inverseJoinColumns = @JoinColumn(name = "fk_usuario")
    )
    private Set<Usuario> usuarios = new HashSet<>();

    // Tareas del equipo: se borran al borrar el equipo
    @OneToMany(mappedBy = "equipo", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<TareaEquipo> tareas = new ArrayList<>();

    // Actividad reciente del equipo (historia 011). Se borra con el equipo.
    @OneToMany(mappedBy = "equipo", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<ActividadEquipo> actividades = new ArrayList<>();

    public Equipo() {}
    // Constructor mínimo que recibe el nombre
    public Equipo(String nombre) {
        this.nombre = nombre;
    }
    //constructor sobrecargado con descripcio
    public Equipo(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "lider_id")
    private Usuario lider;

    // Miembros que ayudan al líder a organizar el equipo (historia 017)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "equipo_colaboradores",
            joinColumns = @JoinColumn(name = "equipo_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id")
    )
    private Set<Usuario> colaboradores = new HashSet<>();

    public Set<Usuario> getColaboradores() {
        return colaboradores;
    }

    public Usuario getLider() {
        return lider;
    }

    public void setLider(Usuario lider) {
        this.lider = lider;
    }

    // Getters y Setters previos
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public List<TareaEquipo> getTareas() {
        return tareas;
    }
    public List<ActividadEquipo> getActividades() {
        return actividades;
    }


    //método helper para obtener los usuarios del equipo
    public Set<Usuario> getUsuarios() {
        return usuarios;
    }

    //método helper para añadir un usuario al equipo
    public void addUsuario(Usuario usuario) {
        this.usuarios.add(usuario);
        usuario.getEquipos().add(this);
    }

    //método helper para eliminar un usuario del equipo
    public void removeUsuario(Usuario usuario) {
        this.getUsuarios().remove(usuario);
        usuario.getEquipos().remove(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Equipo equipo = (Equipo) o;

        // Si ambos tienen id, comparamos por id
        if (id != null && equipo.id != null) {
            return Objects.equals(id, equipo.id);
        }
        // Si no tienen id, comparamos por nombre
        return Objects.equals(nombre, equipo.nombre);
    }

    @Override
    public int hashCode() {
        // Generamos el hashCode basándonos en el id si existe, o en el nombre si es nulo
        if (id != null) {
            return Objects.hash(id);
        }
        return Objects.hash(nombre);
    }
}