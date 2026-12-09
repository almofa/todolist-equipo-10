package madstodolist.model;

public class Etiqueta {

    private String nombre;

    private String color;

    private Usuario usuario;

    public Etiqueta(Usuario usuario, String nombre, String color) {
        this.nombre = nombre;
        this.color = color;
        setUsuario(usuario);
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

    public void setUsuario(Usuario usuario) {
        if (this.usuario != usuario) {
            this.usuario = usuario;
            usuario.addEtiqueta(this);
        }
    }
}
