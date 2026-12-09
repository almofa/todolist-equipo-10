package madstodolist.service;

import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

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
}
