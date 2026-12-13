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

    // Equipo con Nicole como líder y Ana e Iker como miembros. Devuelve {equipo, nicole, ana, iker}
    Long[] crearEquipo() {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long ikerId = addUsuario("iker@ua", "Iker");
        Long equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.añadirUsuarioAEquipo(equipoId, ikerId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        return new Long[]{equipoId, nicoleId, anaId, ikerId};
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

    @Test
    public void elLiderHaceColaboradorAUnMiembro() {
        // GIVEN
        // Un equipo con Nicole como líder y Ana e Iker como miembros
        Long[] e = crearEquipo();

        // WHEN
        // Nicole hace colaboradora a Ana
        equipoService.hacerColaborador(e[0], e[1], e[2]);

        // THEN
        // Ana es la única colaboradora del equipo
        assertThat(equipoService.colaboradoresEquipo(e[0]))
                .extracting(UsuarioData::getId).containsExactly(e[2]);
    }
}
