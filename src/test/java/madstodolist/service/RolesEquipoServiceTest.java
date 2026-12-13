package madstodolist.service;

import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

// Tests de la historia 017: roles en el equipo (colaboradores)
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class RolesEquipoServiceTest {

    @Autowired
    EquipoService equipoService;

    @Autowired
    TareaEquipoService tareaEquipoService;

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
    public void unMiembroRecienAnadidoNoEsColaborador() {
        // GIVEN
        // Un equipo con Nicole como líder y Ana como miembro
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);

        // WHEN, THEN
        // El equipo todavía no tiene colaboradores
        assertThat(equipoService.colaboradoresEquipo(equipoId)).isEmpty();
    }
}
