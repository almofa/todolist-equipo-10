package madstodolist.service;

import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de la historia 009: tablero Kanban de las tareas del equipo
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TableroEquipoServiceTest {

    @Autowired
    TareaEquipoService tareaEquipoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    private Long nicoleId;
    private Long equipoId;

    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Equipo con Nicole como miembro
    void crearEquipo() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
    }

    @Test
    public void tareaRecienCreadaEstaPendiente() {
        crearEquipo();

        TareaEquipoData tarea = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login");

        assertThat(tarea.getEstado()).isEqualTo("PENDIENTE");
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getEstado()).isEqualTo("PENDIENTE");
    }

    @Test
    public void miembroMueveUnaTareaAEnCurso() {
        crearEquipo();
        Long anaId = addUsuario("ana@ua", "Ana");
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        // Ana (otra miembro) mueve la tarea a En curso
        TareaEquipoData tarea = tareaEquipoService.moverTareaEquipo(tareaId, anaId, "EN_CURSO");

        // El cambio se guarda y lo ven los demás miembros
        assertThat(tarea.getEstado()).isEqualTo("EN_CURSO");
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getEstado()).isEqualTo("EN_CURSO");
        assertThat(tarea.isCompletada()).isFalse();
    }

    @Test
    public void moverAHechaCompletaLaTareaYSacarlaDeHechaLaDescompleta() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        // A Hecha: queda completada
        assertThat(tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "HECHA").isCompletada()).isTrue();

        // De vuelta a En curso: deja de estar completada
        TareaEquipoData tarea = tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "EN_CURSO");
        assertThat(tarea.isCompletada()).isFalse();
        assertThat(tarea.getEstado()).isEqualTo("EN_CURSO");
    }

    @Test
    public void completarYDescompletarConElBotonActualizaLaColumna() {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "EN_CURSO");

        // ✓ en la página del equipo: pasa a Hecha
        assertThat(tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, nicoleId).getEstado()).isEqualTo("HECHA");

        // ↺: vuelve a Pendiente
        TareaEquipoData tarea = tareaEquipoService.cambiarEstadoTareaEquipo(tareaId, nicoleId);
        assertThat(tarea.getEstado()).isEqualTo("PENDIENTE");
        assertThat(tarea.isCompletada()).isFalse();
    }

    @Test
    public void moverConEstadoNoValidoOSinSerMiembroLanzaExcepcion() {
        crearEquipo();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();

        // Estado que no existe o vacío
        assertThatThrownBy(() -> tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "ARCHIVADA"))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("Estado no válido");
        assertThatThrownBy(() -> tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, null))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("Estado no válido");

        // Usuario que no es miembro
        assertThatThrownBy(() -> tareaEquipoService.moverTareaEquipo(tareaId, ajenoId, "HECHA"))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");

        // La tarea no ha cambiado
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getEstado()).isEqualTo("PENDIENTE");

        // En minúsculas también se acepta
        assertThat(tareaEquipoService.moverTareaEquipo(tareaId, nicoleId, "en_curso").getEstado()).isEqualTo("EN_CURSO");
    }
}
