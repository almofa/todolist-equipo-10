package madstodolist.service;

import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Test
    public void soloSePuedeHacerColaboradorAUnMiembroQueNoEsElLiderYSoloLoHaceElLider() {
        // GIVEN
        // Un equipo con Nicole como líder y Ana e Iker como miembros, y un usuario de fuera
        Long[] e = crearEquipo();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");

        // WHEN, THEN
        // Ana, que no es líder, no puede nombrar colaboradores
        assertThatThrownBy(() -> equipoService.hacerColaborador(e[0], e[2], e[3]))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("Solo el líder");
        // No se puede hacer colaborador a alguien que no pertenece al equipo
        assertThatThrownBy(() -> equipoService.hacerColaborador(e[0], e[1], ajenoId))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");
        // El líder no puede ser también colaborador
        assertThatThrownBy(() -> equipoService.hacerColaborador(e[0], e[1], e[1]))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("ya es el líder");
        // Y no se ha añadido ningún colaborador
        assertThat(equipoService.colaboradoresEquipo(e[0])).isEmpty();
    }

    @Test
    public void elLiderQuitaElRolDeColaborador() {
        // GIVEN
        // Ana e Iker son colaboradores del equipo de Nicole
        Long[] e = crearEquipo();
        equipoService.hacerColaborador(e[0], e[1], e[2]);
        equipoService.hacerColaborador(e[0], e[1], e[3]);

        // WHEN
        // Nicole le quita el rol a Ana
        equipoService.quitarColaborador(e[0], e[1], e[2]);

        // THEN
        // Solo queda Iker como colaborador, y Ana sigue siendo miembro del equipo
        assertThat(equipoService.colaboradoresEquipo(e[0]))
                .extracting(UsuarioData::getId).containsExactly(e[3]);
        assertThat(equipoService.usuariosEquipo(e[0]))
                .extracting(UsuarioData::getId).contains(e[2]);
        // Un miembro que no es el líder no puede quitar el rol
        assertThatThrownBy(() -> equipoService.quitarColaborador(e[0], e[2], e[3]))
                .isInstanceOf(EquipoServiceException.class)
                .hasMessageContaining("Solo el líder");
    }

    @Test
    public void unColaboradorPuedeAsignarTareasYUnMiembroNormalNo() {
        // GIVEN
        // Ana es colaboradora del equipo de Nicole, Iker es un miembro normal y hay una tarea sin asignar
        Long[] e = crearEquipo();
        equipoService.hacerColaborador(e[0], e[1], e[2]);
        Long tareaId = tareaEquipoService.crearTareaEquipo(e[0], e[1], "Diseñar el login").getId();

        // WHEN
        // Ana asigna la tarea a Iker
        TareaEquipoData tarea = tareaEquipoService.asignarTareaEquipo(tareaId, e[2], e[3]);

        // THEN
        // La tarea queda asignada a Iker
        assertThat(tarea.getAsignadoId()).isEqualTo(e[3]);
        // Pero Iker, que es un miembro normal, no puede asignarla
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, e[3], e[2]))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("Solo el líder o un colaborador");
        // Y si a Ana le quitan el rol, tampoco puede
        equipoService.quitarColaborador(e[0], e[1], e[2]);
        assertThatThrownBy(() -> tareaEquipoService.asignarTareaEquipo(tareaId, e[2], e[2]))
                .isInstanceOf(TareaEquipoServiceException.class);
    }

    @Test
    public void unColaboradorDejaDeSerloAlSalirDelEquipoOAlPasarASerLider() {
        // GIVEN
        // Ana e Iker son colaboradores del equipo de Nicole
        Long[] e = crearEquipo();
        equipoService.hacerColaborador(e[0], e[1], e[2]);
        equipoService.hacerColaborador(e[0], e[1], e[3]);

        // WHEN
        // Ana sale del equipo y Nicole le pasa el liderazgo a Iker
        equipoService.eliminarUsuarioDeEquipo(e[0], e[2]);
        equipoService.transferirLiderazgo(e[0], e[3], e[1]);

        // THEN
        // Ya no queda ningún colaborador: Ana no está en el equipo e Iker ahora es el líder
        assertThat(equipoService.colaboradoresEquipo(e[0])).isEmpty();
    }

    @Test
    public void borrarUnEquipoConColaboradoresNoDaError() {
        // GIVEN
        // Un equipo con una colaboradora
        Long[] e = crearEquipo();
        equipoService.hacerColaborador(e[0], e[1], e[2]);

        // WHEN
        // Se borra el equipo
        equipoService.borrarEquipo(e[0]);

        // THEN
        // El equipo ya no existe y la colaboradora sigue siendo un usuario de la aplicación
        assertThatThrownBy(() -> equipoService.recuperarEquipo(e[0]))
                .isInstanceOf(EquipoServiceException.class);
        assertThat(usuarioService.findById(e[2])).isNotNull();
    }
}
