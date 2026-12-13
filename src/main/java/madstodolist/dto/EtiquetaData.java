package madstodolist.dto;

import java.io.Serializable;
import java.util.Objects;

public class EtiquetaData implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String nombre;
    private String color;
    private Long usuarioId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EtiquetaData)) return false;
        EtiquetaData etiquetaData = (EtiquetaData) o;
        return Objects.equals(id, etiquetaData.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
