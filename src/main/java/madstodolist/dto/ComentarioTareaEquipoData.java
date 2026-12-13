package madstodolist.dto;

import java.time.LocalDateTime;
import java.util.Objects;

// Datos de un comentario de una tarea de equipo que se pasan a las vistas
public class ComentarioTareaEquipoData {

    private Long id;
    private String texto;
    private LocalDateTime fecha;
    private Long autorId;
    private String autorNombre;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Long getAutorId() { return autorId; }
    public void setAutorId(Long autorId) { this.autorId = autorId; }
    public String getAutorNombre() { return autorNombre; }
    public void setAutorNombre(String autorNombre) { this.autorNombre = autorNombre; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return Objects.equals(id, ((ComentarioTareaEquipoData) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
