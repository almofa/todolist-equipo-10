package madstodolist.model;

public class Etiqueta {

    private String nombre;

    private String color;

    private Usuario usuario;

    public Etiqueta(Usuario usuario, String nombre, String color) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.color = color;
    }

    public String getNombre() {
        return nombre;
    }

    public String getColor() {
        return color;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
