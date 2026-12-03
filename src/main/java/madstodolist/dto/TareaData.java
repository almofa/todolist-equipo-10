package madstodolist.dto;

import javax.persistence.Column;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Data Transfer Object para la clase Tarea
public class TareaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String titulo;
    private Long usuarioId;  // Esta es la ID del usuario asociado
    private boolean completada;
    private String prioridad;

    // Getters y setters
    @Column(nullable = false)
    private Integer progreso = 0;

    public Integer getProgreso() {
        return progreso;
    }

    public void setProgreso(Integer progreso) {
        if (progreso == null) {
            this.progreso = 0;
        } else if (progreso < 0) {
            this.progreso = 0;
        } else if (progreso > 100) {
            this.progreso = 100;
        } else {
            this.progreso = progreso;
        }
    }

    public String getColorProgreso() {
        int p = (progreso != null) ? progreso : 0;
        if (p >= 100) {
            return "success";
        } else if (p >= 50) {
            return "info";
        } else if (p > 0) {
            return "warning";
        }
        return "secondary";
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

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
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

    // Sobreescribimos equals y hashCode para que dos tareas sean iguales
    // si tienen el mismo ID (ignoramos el resto de atributos)

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TareaData)) return false;
        TareaData tareaData = (TareaData) o;
        return Objects.equals(id, tareaData.id);
    }

    private LocalDate fechaInicio;
    private LocalDate fechaFin;

    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private List<SubtareaData> subtareas = new ArrayList<>();

    public List<SubtareaData> getSubtareas() { return subtareas; }
    public void setSubtareas(List<SubtareaData> subtareas) { this.subtareas = subtareas; }

    public String getColorCalendario() {
        String[] fondos = {
                "#dbeafe", // Azul
                "#dcfce7", // Verde
                "#fef3c7", // Amarillo
                "#fce7f3", // Rosa
                "#e0e7ff", // Violeta
                "#ffedd5"  // Naranja
        };
        String[] bordes = {
                "#3b82f6",
                "#22c55e",
                "#f59e0b",
                "#ec4899",
                "#6366f1",
                "#f97316"
        };
        Long idTarea = this.getId();
        int idx = (idTarea == null) ? 0 : (int) (Math.abs(idTarea) % fondos.length);
        return "background-color: " + fondos[idx] + "; border-left: 4px solid " + bordes[idx] + ";";
    }
}
