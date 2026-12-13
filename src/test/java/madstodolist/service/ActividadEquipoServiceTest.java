package madstodolist.service;

import madstodolist.dto.ActividadEquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.repository.ActividadEquipoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de la historia 011: actividad reciente del equipo
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ActividadEquipoServiceTest {

    @Autowired
    TareaEquipoService tareaEquipoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    private Long nicoleId;   // líder
    private Long anaId;
    private Long equipoId;

    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Equipo con Nicole (líder) y Ana como miembros, sin tareas
    void crearEquipo() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        anaId = addUsuario("ana@ua", "Ana");
        equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
    }

    // Textos de la actividad ("Autor descripción"), de la más reciente a la más antigua
    List<String> textos() {
        return tareaEquipoService.actividadEquipo(equipoId, nicoleId).stream()
                .map(a -> a.getAutorNombre() + " " + a.getDescripcion())
                .collect(Collectors.toList());
    }

    @Test
    public void crearUnaTareaQuedaRegistradoEnLaActividad() {
        crearEquipo();
        LocalDateTime antes = LocalDateTime.now().minusSeconds(1);

        tareaEquipoService.crearTareaEquipo(equipoId, anaId, "Diseñar el login");

        List<ActividadEquipoData> actividad = tareaEquipoService.actividadEquipo(equipoId, nicoleId);
        assertThat(actividad).hasSize(1);
        assertThat(actividad.get(0).getAutorNombre()).isEqualTo("Ana");
        assertThat(actividad.get(0).getDescripcion()).isEqualTo("creó la tarea «Diseñar el login»");
        assertThat(actividad.get(0).getFecha()).isAfter(antes);
    }

    @Test
    public void completarReabrirYMoverEnElTableroQuedanRegistrados() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, anaId);           // completar con el botón
        tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, anaId);           // reabrir con el botón
        tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "EN_CURSO");    // tablero
        tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "HECHA");       // tablero: es completarla
        tareaEquipoService.moverTareaEquipo(tareaId, anaId, "PENDIENTE");      // tablero: es reabrirla

        assertThat(textos()).containsExactly(
                "Ana reabrió la tarea «Diseñar el login»",
                "Nicole completó la tarea «Diseñar el login»",
                "Nicole movió la tarea «Diseñar el login» a En curso",
                "Ana reabrió la tarea «Diseñar el login»",
                "Ana completó la tarea «Diseñar el login»",
                "Nicole creó la tarea «Diseñar el login»");
    }

    @Test
    public void asignarQuitarLaAsignacionYComentarQuedanRegistrados() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Me pongo con ella");
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, null);

        assertThat(textos()).containsExactly(
                "Nicole dejó sin asignar la tarea «Diseñar el login»",
                "Ana comentó la tarea «Diseñar el login»",
                "Nicole asignó la tarea «Diseñar el login» a Ana",
                "Nicole creó la tarea «Diseñar el login»");
    }

    @Test
    public void borrarUnaTareaQuedaRegistradoYSuActividadAnteriorSeSigueViendo() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea temporal").getId();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Esta sobra");

        tareaEquipoService.borrarTareaEquipo(tareaId, anaId);

        assertThat(textos()).containsExactly(
                "Ana borró la tarea «Tarea temporal»",
                "Ana comentó la tarea «Tarea temporal»",
                "Nicole creó la tarea «Tarea temporal»");
    }

    @Test
    public void lasAccionesQueFallanNoQuedanRegistradas() {
        crearEquipo();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        // Comentario vacío, usuario que no es miembro, asignar sin ser líder y columna que no existe
        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "  "))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.crearTareaEquipo(equipoId, ajenoId, "Intrusa"))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, anaId, anaId))
                .isInstanceOf(TareaEquipoServiceException.class);
        assertThatThrownBy(() -> tareaEquipoService.moverTareaEquipo(tareaId, anaId, "ARCHIVADA"))
                .isInstanceOf(TareaEquipoServiceException.class);

        assertThat(textos()).containsExactly("Nicole creó la tarea «Diseñar el login»");
    }

    @Test
    public void unUsuarioQueNoEsMiembroNoVeLaActividad() {
        crearEquipo();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login");

        assertThatThrownBy(() -> tareaEquipoService.actividadEquipo(equipoId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");
        assertThatThrownBy(() -> tareaEquipoService.actividadEquipo(999L, nicoleId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("No existe el equipo");
    }

    @Autowired
    ActividadEquipoRepository actividadRepository;

    @Test
    public void alBorrarElEquipoSeBorraSuActividad() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Hola");
        assertThat(actividadRepository.count()).isEqualTo(2);

        equipoService.borrarEquipo(equipoId);

        assertThat(actividadRepository.count()).isZero();
    }
}
