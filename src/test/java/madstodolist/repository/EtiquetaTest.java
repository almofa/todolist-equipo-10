package madstodolist.repository;

import madstodolist.model.Etiqueta;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EtiquetaTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    EtiquetaRepository etiquetaRepository;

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

    //
    // Tests EtiquetaRepository.
    // El uso de @Transactional es para que las llamadas a los métodos del
    // repositorio se hagan en la misma transacción.
    //

    @Test
    @Transactional
    public void guardarEtiquetaEnBaseDatos() {
        // GIVEN
        // Un usuario en la base de datos.

        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Etiqueta etiqueta = new Etiqueta(usuario, "Universidad", "#ff0000");

        // WHEN
        // salvamos la etiqueta en la BD,

        etiquetaRepository.save(etiqueta);

        // THEN
        // se actualiza el id de la etiqueta,

        assertThat(etiqueta.getId()).isNotNull();

        // y con ese identificador se recupera de la base de datos la etiqueta
        // con los valores correctos de las propiedades y la relación con el usuario.

        Etiqueta etiquetaBD = etiquetaRepository.findById(etiqueta.getId()).orElse(null);
        assertThat(etiquetaBD.getNombre()).isEqualTo("Universidad");
        assertThat(etiquetaBD.getColor()).isEqualTo("#ff0000");
        assertThat(etiquetaBD.getUsuario()).isEqualTo(usuario);
    }

    @Test
    @Transactional
    public void buscarEtiquetasDeUnUsuarioOrdenadasPorNombre() {
        // GIVEN
        // Dos usuarios en la base de datos, el primero con dos etiquetas
        // y el segundo con una,

        Usuario usuario = new Usuario("user@ua");
        Usuario otroUsuario = new Usuario("otro@ua");
        usuarioRepository.save(usuario);
        usuarioRepository.save(otroUsuario);

        Etiqueta universidad = new Etiqueta(usuario, "Universidad", "#ff0000");
        Etiqueta casa = new Etiqueta(usuario, "Casa", "#00ff00");
        Etiqueta trabajo = new Etiqueta(otroUsuario, "Trabajo", "#0000ff");
        etiquetaRepository.save(universidad);
        etiquetaRepository.save(casa);
        etiquetaRepository.save(trabajo);

        // WHEN
        // buscamos las etiquetas del primer usuario,

        List<Etiqueta> etiquetas = etiquetaRepository.findByUsuarioIdOrderByNombreAsc(usuario.getId());

        // THEN
        // se obtienen solo sus etiquetas, ordenadas alfabéticamente por nombre.

        assertThat(etiquetas).containsExactly(casa, universidad);
    }
}
