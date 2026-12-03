package madstodolist.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TareaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String titulo;
    private Long usuarioId;
    private boolean completada;
    private String prioridad;
    private String dificultad;
    private Integer progreso = 0;
    private List<SubtareaData> subtareas = new ArrayList<>();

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

    public int getPuntosEsfuerzo() {
        if ("DIFICIL".equals(dificultad)) {
            return 3;
        } else if ("FACIL".equals(dificultad)) {
            return 1;
        }
        return 2;
    }

    public List<SubtareaData> getSubtareas() {
        return subtareas;
    }

    public void setSubtareas(List<SubtareaData> subtareas) {
        this.subtareas = subtareas;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TareaData)) return false;
        TareaData tareaData = (TareaData) o;
        return Objects.equals(id, tareaData.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}