package madstodolist.service;

import madstodolist.dto.EtiquetaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EtiquetaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    EtiquetaService etiquetaService;

    @Autowired
    TareaService tareaService;

    Long addUsuarioBD() {
        return addUsuarioBD("user@ua");
    }

    Long addUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void testNuevaEtiquetaUsuario() {
        // GIVEN
        // Un usuario en la base de datos,

        Long usuarioId = addUsuarioBD();

        // WHEN
        // creamos una etiqueta para ese usuario,

        EtiquetaData etiqueta = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // THEN
        // se devuelve la etiqueta guardada con su id, nombre, color y usuario.

        assertThat(etiqueta.getId()).isNotNull();
        assertThat(etiqueta.getNombre()).isEqualTo("Universidad");
        assertThat(etiqueta.getColor()).isEqualTo("#ff0000");
        assertThat(etiqueta.getUsuarioId()).isEqualTo(usuarioId);
    }

    @Test
    public void testAllEtiquetasUsuarioDevuelveSoloLasSuyasOrdenadasPorNombre() {
        // GIVEN
        // Dos usuarios en la base de datos, el primero con dos etiquetas
        // y el segundo con una,

        Long usuarioId = addUsuarioBD();
        Long otroUsuarioId = addUsuarioBD("otro@ua");

        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Trabajo", "#0000ff");

        // WHEN
        // pedimos las etiquetas del primer usuario,

        List<EtiquetaData> etiquetas = etiquetaService.allEtiquetasUsuario(usuarioId);

        // THEN
        // se devuelven solo sus etiquetas, ordenadas por nombre.

        assertThat(etiquetas).containsExactly(casa, universidad);
    }

    @Test
    public void testNuevaEtiquetaConNombreVacioLanzaExcepcion() {
        // GIVEN
        // Un usuario en la base de datos,

        Long usuarioId = addUsuarioBD();

        // WHEN, THEN
        // al crear una etiqueta con el nombre vacío o solo con espacios se lanza
        // una excepción,

        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioId, "", "#ff0000"))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioId, "   ", "#ff0000"))
                .isInstanceOf(EtiquetaServiceException.class);

        // y no se guarda ninguna etiqueta.

        assertThat(etiquetaService.allEtiquetasUsuario(usuarioId)).isEmpty();
    }

    @Test
    public void testNombreDeEtiquetaUnicoPorUsuario() {
        // GIVEN
        // Dos usuarios en la base de datos y el primero ya tiene una etiqueta "Universidad",

        Long usuarioId = addUsuarioBD();
        Long otroUsuarioId = addUsuarioBD("otro@ua");
        etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN, THEN
        // si el primer usuario crea otra etiqueta "Universidad" se lanza una excepción,

        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#00ff00"))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThat(etiquetaService.allEtiquetasUsuario(usuarioId)).hasSize(1);

        // pero el segundo usuario sí puede crear su propia etiqueta "Universidad".

        EtiquetaData etiquetaOtro = etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Universidad", "#0000ff");
        assertThat(etiquetaService.allEtiquetasUsuario(otroUsuarioId)).containsExactly(etiquetaOtro);
    }

    @Test
    public void testNuevaEtiquetaUsuarioInexistenteLanzaExcepcion() {
        // GIVEN
        // Un identificador de usuario que no existe en la base de datos,

        Long usuarioInexistenteId = 999L;

        // WHEN, THEN
        // al crear una etiqueta para ese usuario se lanza una excepción.

        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioInexistenteId, "Universidad", "#ff0000"))
                .isInstanceOf(EtiquetaServiceException.class);
    }

    @Test
    public void testModificarEtiqueta() {
        // GIVEN
        // Un usuario con una etiqueta en la base de datos,

        Long usuarioId = addUsuarioBD();
        EtiquetaData etiqueta = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN
        // cambiamos su nombre y su color,

        EtiquetaData modificada = etiquetaService.modificaEtiqueta(etiqueta.getId(), "Clases", "#00ff00");

        // THEN
        // se devuelve la etiqueta modificada y los cambios quedan guardados en la BD.

        assertThat(modificada.getNombre()).isEqualTo("Clases");
        assertThat(modificada.getColor()).isEqualTo("#00ff00");

        List<EtiquetaData> etiquetas = etiquetaService.allEtiquetasUsuario(usuarioId);
        assertThat(etiquetas).hasSize(1);
        assertThat(etiquetas.get(0).getNombre()).isEqualTo("Clases");
        assertThat(etiquetas.get(0).getColor()).isEqualTo("#00ff00");
    }

    @Test
    public void testModificarEtiquetaConNombreVacioORepetidoLanzaExcepcion() {
        // GIVEN
        // Un usuario con dos etiquetas, "Casa" y "Universidad",

        Long usuarioId = addUsuarioBD();
        etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN, THEN
        // al cambiar el nombre de "Universidad" por uno vacío o por "Casa"
        // se lanza una excepción,

        assertThatThrownBy(() -> etiquetaService.modificaEtiqueta(universidad.getId(), "  ", "#ff0000"))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThatThrownBy(() -> etiquetaService.modificaEtiqueta(universidad.getId(), "Casa", "#ff0000"))
                .isInstanceOf(EtiquetaServiceException.class);

        // la etiqueta no cambia,

        List<EtiquetaData> etiquetas = etiquetaService.allEtiquetasUsuario(usuarioId);
        assertThat(etiquetas).extracting(EtiquetaData::getNombre).containsExactly("Casa", "Universidad");

        // y mantener el mismo nombre cambiando solo el color sí está permitido.

        EtiquetaData modificada = etiquetaService.modificaEtiqueta(universidad.getId(), "Universidad", "#0000ff");
        assertThat(modificada.getColor()).isEqualTo("#0000ff");
    }

    @Test
    public void testBorrarEtiqueta() {
        // GIVEN
        // Un usuario con dos etiquetas en la base de datos,

        Long usuarioId = addUsuarioBD();
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN
        // borramos una de ellas,

        etiquetaService.borraEtiqueta(universidad.getId());

        // THEN
        // el usuario solo conserva la otra,

        assertThat(etiquetaService.allEtiquetasUsuario(usuarioId)).containsExactly(casa);

        // y borrar una etiqueta que no existe lanza una excepción.

        assertThatThrownBy(() -> etiquetaService.borraEtiqueta(universidad.getId()))
                .isInstanceOf(EtiquetaServiceException.class);
    }

    @Test
    public void testBuscarEtiquetaPorId() {
        // GIVEN
        // Un usuario con una etiqueta en la base de datos,

        Long usuarioId = addUsuarioBD();
        EtiquetaData etiqueta = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN
        // buscamos la etiqueta por su id,

        EtiquetaData etiquetaBD = etiquetaService.findById(etiqueta.getId());

        // THEN
        // se obtienen sus datos, incluido el usuario al que pertenece,

        assertThat(etiquetaBD.getNombre()).isEqualTo("Universidad");
        assertThat(etiquetaBD.getUsuarioId()).isEqualTo(usuarioId);

        // y si la etiqueta no existe se devuelve null.

        assertThat(etiquetaService.findById(999L)).isNull();
    }

    @Test
    public void testColorDeEtiquetaDebeSerHexadecimal() {
        // GIVEN
        // Un usuario con una etiqueta,

        Long usuarioId = addUsuarioBD();
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN, THEN
        // no se puede crear ni modificar una etiqueta con un color que no sea
        // hexadecimal #rrggbb (evita inyectar CSS en la vista),

        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "red;width:9999px"))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThatThrownBy(() -> etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", null))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThatThrownBy(() -> etiquetaService.modificaEtiqueta(universidad.getId(), "Universidad", "#fff"))
                .isInstanceOf(EtiquetaServiceException.class);

        // y la etiqueta original no cambia,

        assertThat(etiquetaService.findById(universidad.getId()).getColor()).isEqualTo("#ff0000");

        // pero sí se aceptan hexadecimales en mayúsculas.

        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00FF00");
        assertThat(casa.getColor()).isEqualTo("#00FF00");
    }

    @Test
    public void testAsignarEtiquetasATarea() {
        // GIVEN
        // Un usuario con una tarea y dos etiquetas,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // WHEN
        // asignamos las dos etiquetas a la tarea (una de ellas dos veces),

        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // THEN
        // la tarea tiene las dos etiquetas, sin repetir y ordenadas por nombre.

        List<EtiquetaData> etiquetas = etiquetaService.etiquetasDeTarea(tarea.getId());
        assertThat(etiquetas).extracting(EtiquetaData::getNombre).containsExactly("Universidad", "Urgente");
    }

    @Test
    public void testAsignarEtiquetaDeOtroUsuarioOInexistenteLanzaExcepcion() {
        // GIVEN
        // Dos usuarios, el primero con una tarea y el segundo con una etiqueta,

        Long usuarioId = addUsuarioBD("user@ua");
        Long otroUsuarioId = addUsuarioBD("otro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData etiquetaAjena = etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Trabajo", "#0000ff");

        // WHEN, THEN
        // no se puede asignar a la tarea una etiqueta de otro usuario,

        assertThatThrownBy(() -> etiquetaService.asignarEtiquetaATarea(tarea.getId(), etiquetaAjena.getId()))
                .isInstanceOf(EtiquetaServiceException.class);

        // ni una etiqueta o una tarea que no existen,

        assertThatThrownBy(() -> etiquetaService.asignarEtiquetaATarea(tarea.getId(), 999L))
                .isInstanceOf(EtiquetaServiceException.class);
        assertThatThrownBy(() -> etiquetaService.asignarEtiquetaATarea(999L, etiquetaAjena.getId()))
                .isInstanceOf(EtiquetaServiceException.class);

        // y la tarea sigue sin etiquetas.

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void testQuitarEtiquetaDeTarea() {
        // GIVEN
        // Una tarea con dos etiquetas asignadas,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // WHEN
        // quitamos una de las etiquetas de la tarea,

        etiquetaService.quitarEtiquetaDeTarea(tarea.getId(), urgente.getId());

        // THEN
        // la tarea solo conserva la otra etiqueta,

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId()))
                .extracting(EtiquetaData::getNombre).containsExactly("Universidad");

        // y la etiqueta quitada sigue existiendo entre las del usuario.

        assertThat(etiquetaService.allEtiquetasUsuario(usuarioId))
                .extracting(EtiquetaData::getNombre).containsExactly("Universidad", "Urgente");
    }

    @Test
    public void testBorrarEtiquetaAsignadaLaQuitaDeSusTareas() {
        // GIVEN
        // Una tarea con dos etiquetas asignadas,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // WHEN
        // borramos una de las etiquetas,

        etiquetaService.borraEtiqueta(urgente.getId());

        // THEN
        // la tarea sigue existiendo y solo conserva la otra etiqueta.

        assertThat(tareaService.findById(tarea.getId())).isNotNull();
        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId()))
                .extracting(EtiquetaData::getNombre).containsExactly("Universidad");
    }

    @Test
    public void testBorrarTareaConEtiquetasNoBorraLasEtiquetas() {
        // GIVEN
        // Una tarea con una etiqueta asignada,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // WHEN
        // borramos la tarea,

        tareaService.borraTarea(tarea.getId());

        // THEN
        // la etiqueta sigue existiendo entre las del usuario.

        assertThat(tareaService.findById(tarea.getId())).isNull();
        assertThat(etiquetaService.allEtiquetasUsuario(usuarioId))
                .extracting(EtiquetaData::getNombre).containsExactly("Universidad");
    }

    @Test
    public void testTareaDataIncluyeSusEtiquetasOrdenadas() {
        // GIVEN
        // Una tarea con dos etiquetas asignadas y otra tarea sin etiquetas,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        TareaData tareaSinEtiquetas = tareaService.nuevaTareaUsuario(usuarioId, "Comprar pan");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // WHEN
        // recuperamos las tareas desde el servicio de tareas,

        TareaData tareaBD = tareaService.findById(tarea.getId());
        TareaData tareaSinEtiquetasBD = tareaService.findById(tareaSinEtiquetas.getId());

        // THEN
        // el DTO de la tarea incluye sus etiquetas, con su color, ordenadas por nombre,

        assertThat(tareaBD.getEtiquetas()).extracting(EtiquetaData::getNombre)
                .containsExactly("Universidad", "Urgente");
        assertThat(tareaBD.getEtiquetas()).extracting(EtiquetaData::getColor)
                .containsExactly("#ff0000", "#ffa500");

        // y la tarea sin etiquetas devuelve una lista vacía.

        assertThat(tareaSinEtiquetasBD.getEtiquetas()).isEmpty();
    }

    @Test
    public void testActualizarEtiquetasDeTarea() {
        // GIVEN
        // Una tarea con la etiqueta "Urgente" y el usuario con otras dos etiquetas,

        Long usuarioId = addUsuarioBD();
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());

        // WHEN
        // actualizamos las etiquetas de la tarea con una nueva selección,

        etiquetaService.actualizarEtiquetasTarea(tarea.getId(), Arrays.asList(universidad.getId(), casa.getId()));

        // THEN
        // la tarea tiene exactamente las etiquetas seleccionadas,

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId()))
                .extracting(EtiquetaData::getNombre).containsExactly("Casa", "Universidad");

        // y con una selección vacía (o nula) se quedan sin etiquetas.

        etiquetaService.actualizarEtiquetasTarea(tarea.getId(), Collections.emptyList());
        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId())).isEmpty();
        etiquetaService.actualizarEtiquetasTarea(tarea.getId(), null);
        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void testActualizarEtiquetasConEtiquetaAjenaNoCambiaNada() {
        // GIVEN
        // Una tarea con una etiqueta y una etiqueta de otro usuario,

        Long usuarioId = addUsuarioBD("user@ua");
        Long otroUsuarioId = addUsuarioBD("otro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData ajena = etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Trabajo", "#0000ff");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());

        // WHEN, THEN
        // si la selección incluye una etiqueta de otro usuario se lanza una excepción,

        assertThatThrownBy(() -> etiquetaService.actualizarEtiquetasTarea(tarea.getId(),
                Arrays.asList(universidad.getId(), ajena.getId())))
                .isInstanceOf(EtiquetaServiceException.class);

        // y la tarea conserva las etiquetas que tenía.

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId()))
                .extracting(EtiquetaData::getNombre).containsExactly("Universidad");
    }
}
