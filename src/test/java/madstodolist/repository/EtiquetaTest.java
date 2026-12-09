package madstodolist.repository;

import madstodolist.model.Etiqueta;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EtiquetaTest {

    //
    // Tests modelo Etiqueta en memoria, sin la conexión con la BD
    //

    @Test
    public void crearEtiqueta() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una nueva etiqueta de ese usuario con un nombre y un color,

        Etiqueta etiqueta = new Etiqueta(usuario, "Universidad", "#ff0000");

        // THEN
        // el nombre, el color y el usuario de la etiqueta son los correctos.

        assertThat(etiqueta.getNombre()).isEqualTo("Universidad");
        assertThat(etiqueta.getColor()).isEqualTo("#ff0000");
        assertThat(etiqueta.getUsuario()).isEqualTo(usuario);
    }

    @Test
    public void laListaDeEtiquetasDeUnUsuarioSeActualizaEnMemoriaConUnaNuevaEtiqueta() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una etiqueta de ese usuario,

        Etiqueta etiqueta = new Etiqueta(usuario, "Universidad", "#ff0000");

        // THEN
        // la etiqueta creada se ha añadido a la lista de etiquetas del usuario.

        assertThat(usuario.getEtiquetas()).contains(etiqueta);
    }
}
