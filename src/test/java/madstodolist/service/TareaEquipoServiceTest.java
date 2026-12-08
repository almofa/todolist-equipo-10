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
}
