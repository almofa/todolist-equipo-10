package madstodolist.dto;

import java.io.Serializable;

public class EstadisticasTareaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private long totalTareas;
    private long tareasCompletadas;
    private long tareasPendientes;
    private int porcentajeCompletadas;
    private int progresoMedio;
    private long totalSubtareas;
    private long subtareasCompletadas;
    private long subtareasPendientes;

    public long getTotalTareas() {
        return totalTareas;
    }

    public void setTotalTareas(long totalTareas) {
        this.totalTareas = totalTareas;
    }

    public long getTareasCompletadas() {
        return tareasCompletadas;
    }

    public void setTareasCompletadas(long tareasCompletadas) {
        this.tareasCompletadas = tareasCompletadas;
    }

    public long getTareasPendientes() {
        return tareasPendientes;
    }

    public void setTareasPendientes(long tareasPendientes) {
        this.tareasPendientes = tareasPendientes;
    }

    public int getPorcentajeCompletadas() {
        return porcentajeCompletadas;
    }

    public void setPorcentajeCompletadas(int porcentajeCompletadas) {
        this.porcentajeCompletadas = porcentajeCompletadas;
    }

    public int getProgresoMedio() {
        return progresoMedio;
    }

    public void setProgresoMedio(int progresoMedio) {
        this.progresoMedio = progresoMedio;
    }

    public long getTotalSubtareas() {
        return totalSubtareas;
    }

    public void setTotalSubtareas(long totalSubtareas) {
        this.totalSubtareas = totalSubtareas;
    }

    public long getSubtareasCompletadas() {
        return subtareasCompletadas;
    }

    public void setSubtareasCompletadas(long subtareasCompletadas) {
        this.subtareasCompletadas = subtareasCompletadas;
    }

    public long getSubtareasPendientes() {
        return subtareasPendientes;
    }

    public void setSubtareasPendientes(long subtareasPendientes) {
        this.subtareasPendientes = subtareasPendientes;
    }
}