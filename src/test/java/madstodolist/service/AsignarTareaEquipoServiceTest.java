package madstodolist.service;

import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de la historia 008: asignar tareas de equipo a miembros
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class AsignarTareaEquipoServiceTest {

    @Autowired
    TareaEquipoService tareaEquipoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void tareaRecienCreadaEstaSinAsignar() {
        // GIVEN
        // Un miembro de un equipo
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);

        // WHEN
        // Crea una tarea en el equipo
        TareaEquipoData tarea = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login");

        // THEN
        // La tarea no está asignada a nadie
        assertThat(tarea.getAsignadoId()).isNull();
        assertThat(tarea.getAsignadoNombre()).isNull();
    }

    @Test
    public void liderAsignaUnaTareaAUnMiembro() {
        // GIVEN
        // Un equipo con Nicole como líder y Ana como miembro, y una tarea sin asignar
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Preparar la base de datos").getId();

        // WHEN
        // La líder asigna la tarea a Ana
        TareaEquipoData tarea = tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);

        // THEN
        // La tarea queda asignada a Ana, también al volver a consultarla
        assertThat(tarea.getAsignadoId()).isEqualTo(anaId);
        assertThat(tarea.getAsignadoNombre()).isEqualTo("Ana");
        assertThat(tareaEquipoService.tareasEquipo(equipoId, anaId).get(0).getAsignadoNombre()).isEqualTo("Ana");
    }

    @Test
    public void liderReasignaYDejaSinAsignarUnaTarea() {
        // GIVEN
        // Nicole es líder, Ana e Iker son miembros, y la tarea está asignada a Ana
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long ikerId = addUsuario("iker@ua", "Iker");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.añadirUsuarioAEquipo(equipoId, ikerId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Escribir los tests").getId();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);

        // WHEN, THEN
        // La reasigna a Iker
        assertThat(tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, ikerId).getAsignadoNombre()).isEqualTo("Iker");

        // y después la deja sin asignar
        TareaEquipoData sinAsignar = tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, null);
        assertThat(sinAsignar.getAsignadoId()).isNull();
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void soloElLiderPuedeAsignarTareas() {
        // GIVEN
        // Un equipo sin líder todavía, con dos miembros y una tarea
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, anaId, "Tarea").getId();

        // WHEN, THEN
        // Sin líder, nadie puede asignar
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, anaId, anaId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("Solo el líder");

        // Con Nicole como líder, Ana (que no es líder) tampoco puede
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, anaId, anaId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("Solo el líder");

        // y la tarea sigue sin asignar
        assertThat(tareaEquipoService.tareasEquipo(equipoId, anaId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void noSePuedeAsignarAUnUsuarioQueNoEsMiembroNiUnaTareaInexistente() {
        // GIVEN
        // Nicole es líder del equipo y Ajeno no pertenece a él
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea").getId();

        // WHEN, THEN
        // No se puede asignar a alguien de fuera del equipo, ni a un usuario que no existe
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, 999L))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("No existe el usuario");
        // ni asignar una tarea que no existe
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(999L, nicoleId, nicoleId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("No existe la tarea");

        // La tarea sigue sin asignar
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void usuarioObtieneLasTareasQueTieneAsignadasEnTodosSusEquipos() {
        // GIVEN
        // Nicole es líder de dos equipos donde también está Ana.
        // Asigna dos tareas a Ana (en equipos distintos) y una a sí misma.
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long backend = equipoService.crearEquipo("Proyecto Backend").getId();
        Long calidad = equipoService.crearEquipo("Equipo de Calidad").getId();
        for (Long equipo : new Long[]{backend, calidad}) {
            equipoService.añadirUsuarioAEquipo(equipo, nicoleId);
            equipoService.añadirUsuarioAEquipo(equipo, anaId);
            equipoService.asignarLiderInicial(equipo, nicoleId);
        }
        Long t1 = tareaEquipoService.crearTareaEquipo(backend, nicoleId, "Diseñar el login").getId();
        Long t2 = tareaEquipoService.crearTareaEquipo(calidad, nicoleId, "Revisar los tests").getId();
        Long t3 = tareaEquipoService.crearTareaEquipo(backend, nicoleId, "Configurar el servidor").getId();
        tareaEquipoService.crearTareaEquipo(backend, nicoleId, "Tarea sin asignar");
        tareaEquipoService.asignarTareaEquipo(t1, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(t2, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(t3, nicoleId, nicoleId);

        // WHEN
        List<TareaEquipoData> deAna = tareaEquipoService.tareasAsignadasUsuario(anaId);

        // THEN
        // Ana solo ve las suyas, ordenadas por nombre de equipo y con el nombre del equipo
        assertThat(deAna).extracting(TareaEquipoData::getTitulo)
                .containsExactly("Revisar los tests", "Diseñar el login");
        assertThat(deAna).extracting(TareaEquipoData::getEquipoNombre)
                .containsExactly("Equipo de Calidad", "Proyecto Backend");

        // y Nicole solo la suya
        assertThat(tareaEquipoService.tareasAsignadasUsuario(nicoleId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("Configurar el servidor");
    }

    @Test
    public void tareasAsignadasDeUnUsuarioInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> tareaEquipoService.tareasAsignadasUsuario(999L))
                .isInstanceOf(TareaEquipoServiceException.class);
    }

    @Test
    public void alSalirDelEquipoSusTareasQuedanSinAsignar() {
        // GIVEN
        // Ana tiene asignada una tarea en el equipo Backend y otra en Calidad
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long backend = equipoService.crearEquipo("Proyecto Backend").getId();
        Long calidad = equipoService.crearEquipo("Equipo de Calidad").getId();
        for (Long equipo : new Long[]{backend, calidad}) {
            equipoService.añadirUsuarioAEquipo(equipo, nicoleId);
            equipoService.añadirUsuarioAEquipo(equipo, anaId);
            equipoService.asignarLiderInicial(equipo, nicoleId);
        }
        Long tareaBackend = tareaEquipoService.crearTareaEquipo(backend, nicoleId, "Diseñar el login").getId();
        Long tareaCalidad = tareaEquipoService.crearTareaEquipo(calidad, nicoleId, "Revisar los tests").getId();
        tareaEquipoService.asignarTareaEquipo(tareaBackend, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(tareaCalidad, nicoleId, anaId);

        // WHEN
        // Ana sale del equipo Backend
        equipoService.eliminarUsuarioDeEquipo(backend, anaId);

        // THEN
        // La tarea de Backend queda sin asignar y la de Calidad sigue siendo suya
        assertThat(tareaEquipoService.tareasEquipo(backend, nicoleId).get(0).getAsignadoId()).isNull();
        assertThat(tareaEquipoService.tareasAsignadasUsuario(anaId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("Revisar los tests");
    }

    @Test
    public void tareasAsignadasDeEquiposConElMismoNombreNoSeMezclan() {
        // GIVEN
        // Dos equipos que se llaman igual; Nicole es líder y miembro de los dos.
        // Las tareas se crean alternando equipos para que los ids queden intercalados.
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoA = equipoService.crearEquipo("Proyecto").getId();
        Long equipoB = equipoService.crearEquipo("Proyecto").getId();
        for (Long equipo : new Long[]{equipoA, equipoB}) {
            equipoService.añadirUsuarioAEquipo(equipo, nicoleId);
            equipoService.asignarLiderInicial(equipo, nicoleId);
        }
        Long b1 = tareaEquipoService.crearTareaEquipo(equipoB, nicoleId, "B1").getId();
        Long a1 = tareaEquipoService.crearTareaEquipo(equipoA, nicoleId, "A1").getId();
        Long b2 = tareaEquipoService.crearTareaEquipo(equipoB, nicoleId, "B2").getId();
        for (Long tarea : new Long[]{b1, a1, b2}) {
            tareaEquipoService.asignarTareaEquipo(tarea, nicoleId, nicoleId);
        }

        // WHEN, THEN
        // Las tareas de cada equipo salen juntas: primero las del equipo A (creado antes) y después las del B
        assertThat(tareaEquipoService.tareasAsignadasUsuario(nicoleId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("A1", "B1", "B2");
    }

    @Test
    public void alSalirElLiderDelEquipoSusTareasQuedanSinAsignar() {
        // GIVEN
        // Nicole es la líder y se ha asignado una tarea; otra está asignada a Ana
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        Long deNicole = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea de la líder").getId();
        Long deAna = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea de Ana").getId();
        tareaEquipoService.asignarTareaEquipo(deNicole, nicoleId, nicoleId);
        tareaEquipoService.asignarTareaEquipo(deAna, nicoleId, anaId);

        // WHEN
        // La líder sale del equipo
        equipoService.eliminarUsuarioDeEquipo(equipoId, nicoleId);

        // THEN
        // Su tarea queda sin asignar y la de Ana sigue asignada a Ana
        assertThat(tareaEquipoService.tareasAsignadasUsuario(nicoleId)).isEmpty();
        assertThat(tareaEquipoService.tareasAsignadasUsuario(anaId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("Tarea de Ana");
    }
}
