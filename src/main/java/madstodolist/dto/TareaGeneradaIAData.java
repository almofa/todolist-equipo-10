package madstodolist.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TareaGeneradaIAData {

    private String titulo;
    private String prioridad;
    private String dificultad;
    private List<String> subtareas = new ArrayList<>();

    public TareaGeneradaIAData() {
    }

    public TareaGeneradaIAData(String titulo, String prioridad, String dificultad, List<String> subtareas) {
        this.titulo = titulo;
        this.prioridad = prioridad;
        this.dificultad = dificultad;
        if (subtareas != null) {
            this.subtareas = new ArrayList<>(subtareas);
        }
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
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

    public List<String> getSubtareas() {
        return subtareas;
    }

    public void setSubtareas(List<String> subtareas) {
        this.subtareas = subtareas != null ? new ArrayList<>(subtareas) : new ArrayList<>();
    }
}