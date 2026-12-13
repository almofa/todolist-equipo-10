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

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoServiceTest {

    @Autowired
    TareaEquipoService tareaEquipoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    // Registra un usuario y devuelve su id
    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void crearYListarTareasDeEquipo() {
        // GIVEN
        // Un usuario que es miembro de un equipo
        Long usuarioId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, usuarioId);

        // WHEN
        // Crea dos tareas en el equipo
        TareaEquipoData tarea = tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, "Diseñar el login");
        tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, "Preparar la base de datos");

        // THEN
        // La tarea devuelta tiene id, título, creador y está pendiente
        assertThat(tarea.getId()).isNotNull();
        assertThat(tarea.getTitulo()).isEqualTo("Diseñar el login");
        assertThat(tarea.getCreadorNombre()).isEqualTo("Nicole");
        assertThat(tarea.isCompletada()).isFalse();

        // y el equipo tiene las dos tareas, en orden de creación
        List<TareaEquipoData> tareas = tareaEquipoService.tareasEquipo(equipoId, usuarioId);
        assertThat(tareas).extracting(TareaEquipoData::getTitulo)
                .containsExactly("Diseñar el login", "Preparar la base de datos");
    }

    @Test
    public void crearTareaEquipoConDatosIncorrectosLanzaExcepcion() {
        // Equipo y usuario inexistentes
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(1L, 1L, "Tarea"))
                .isInstanceOf(TareaEquipoServiceException.class);

        // El equipo existe pero el usuario no
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, 999L, "Tarea"))
                .isInstanceOf(TareaEquipoServiceException.class);

        // Título vacío o con solo espacios
        Long usuarioId = addUsuario("nicole@ua", "Nicole");
        equipoService.añadirUsuarioAEquipo(equipoId, usuarioId);
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, "   "))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, null))
                .isInstanceOf(TareaEquipoServiceException.class);

        // No se ha creado ninguna tarea
        assertThat(tareaEquipoService.tareasEquipo(equipoId, usuarioId)).isEmpty();
    }

    @Test
    public void usuarioQueNoEsMiembroNoPuedeCrearNiVerTareasDelEquipo() {
        // GIVEN
        // Un equipo con un miembro que tiene una tarea, y otro usuario que no es miembro
        Long miembroId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, miembroId);
        tareaEquipoService.crearTareaEquipo(equipoId, miembroId, "Tarea del equipo");

        // WHEN, THEN
        // El usuario ajeno no puede crear tareas ni ver las del equipo
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, ajenoId, "Intrusa"))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.tareasEquipo(equipoId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class);

        // y la tarea intrusa no se ha creado
        assertThat(tareaEquipoService.tareasEquipo(equipoId, miembroId)).hasSize(1);
    }

    @Test
    public void miembroCambiaEstadoDeTareaDelEquipo() {
        // GIVEN
        // Dos miembros de un equipo; uno crea una tarea
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        // WHEN, THEN
        // El otro miembro la completa y luego la vuelve a dejar pendiente
        assertThat(tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, anaId).isCompletada()).isTrue();
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).isCompletada()).isTrue();
        assertThat(tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, anaId).isCompletada()).isFalse();
    }

    @Test
    public void cambiarEstadoSinSerMiembroOTareaInexistenteLanzaExcepcion() {
        Long miembroId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, miembroId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, miembroId, "Tarea").getId();

        assertThatThrownBy(() -> tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.cambiarEstadoTareaEquipo(999L, miembroId))
                .isInstanceOf(TareaEquipoServiceException.class);
        // La tarea sigue pendiente
        assertThat(tareaEquipoService.tareasEquipo(equipoId, miembroId).get(0).isCompletada()).isFalse();
    }

    @Test
    public void borrarTareaDeEquipo() {
        // GIVEN
        // Un equipo con dos tareas y un usuario que no es miembro
        Long miembroId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, miembroId);
        Long tarea1 = tareaEquipoService.crearTareaEquipo(equipoId, miembroId, "Tarea 1").getId();
        tareaEquipoService.crearTareaEquipo(equipoId, miembroId, "Tarea 2");

        // WHEN, THEN
        // El usuario ajeno no puede borrarla
        assertThatThrownBy(() -> tareaEquipoService.borrarTareaEquipo(tarea1, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class);

        // El miembro sí, y solo queda la otra tarea
        // borrar devuelve el id del equipo de la tarea
        assertThat(tareaEquipoService.borrarTareaEquipo(tarea1, miembroId)).isEqualTo(equipoId);
        assertThat(tareaEquipoService.tareasEquipo(equipoId, miembroId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("Tarea 2");

        // Borrar una tarea que ya no existe lanza excepción
        assertThatThrownBy(() -> tareaEquipoService.borrarTareaEquipo(tarea1, miembroId))
                .isInstanceOf(TareaEquipoServiceException.class);
    }

    @Test
    public void borrarEquipoBorraTambienSusTareas() {
        // GIVEN
        // Un equipo con una tarea y otro equipo con otra
        Long usuarioId = addUsuario("nicole@ua", "Nicole");
        Long equipo1 = equipoService.crearEquipo("Proyecto 1").getId();
        Long equipo2 = equipoService.crearEquipo("Proyecto 2").getId();
        equipoService.añadirUsuarioAEquipo(equipo1, usuarioId);
        equipoService.añadirUsuarioAEquipo(equipo2, usuarioId);
        tareaEquipoService.crearTareaEquipo(equipo1, usuarioId, "Tarea del equipo 1");
        tareaEquipoService.crearTareaEquipo(equipo2, usuarioId, "Tarea del equipo 2");

        // WHEN
        // Se borra el primer equipo
        equipoService.borrarEquipo(equipo1);

        // THEN
        // El equipo ya no existe y las tareas del otro equipo siguen ahí
        assertThatThrownBy(() -> tareaEquipoService.tareasEquipo(equipo1, usuarioId))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThat(tareaEquipoService.tareasEquipo(equipo2, usuarioId))
                .extracting(TareaEquipoData::getTitulo).containsExactly("Tarea del equipo 2");
    }

    @Test
    public void tareasDeEquipoNoAparecenEnTareasPersonales() {
        // GIVEN
        // Un usuario con una tarea personal y una tarea en su equipo
        Long usuarioId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, usuarioId);
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea personal");
        tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, "Tarea del equipo");

        // WHEN, THEN
        // Sus tareas personales solo incluyen la personal
        assertThat(tareaService.allTareasUsuario(usuarioId))
                .extracting(t -> t.getTitulo()).containsExactly("Tarea personal");
        assertThat(tareaService.contarTareasPorEstado(usuarioId, false)).isEqualTo(1);
    }

    @Test
    public void crearTareaEquipoConTituloDemasiadoLargoLanzaExcepcion() {
        // GIVEN
        // Un miembro de un equipo
        Long usuarioId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, usuarioId);

        // WHEN, THEN
        // Un título de 255 caracteres se acepta, uno de 256 no
        String titulo255 = new String(new char[255]).replace('\0', 'a');
        assertThat(tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, titulo255).getTitulo()).hasSize(255);
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, usuarioId, titulo255 + "a"))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThat(tareaEquipoService.tareasEquipo(equipoId, usuarioId)).hasSize(1);
    }
}
