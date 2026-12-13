package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaEquipoService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 017: roles en el equipo (colaboradores)
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class RolesEquipoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaEquipoService tareaEquipoService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Long nicoleId;   // líder
    private Long anaId;
    private Long ikerId;
    private Long equipoId;

    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    void logear(Long idUsuario) {
        when(managerUserSession.comprobarUsuarioLogeado()).thenReturn(idUsuario);
        when(managerUserSession.usuarioLogeado()).thenReturn(idUsuario);
    }

    void crearEquipo() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        anaId = addUsuario("ana@ua", "Ana");
        ikerId = addUsuario("iker@ua", "Iker");
        equipoId = equipoService.crearEquipo("Proyecto Backend").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.añadirUsuarioAEquipo(equipoId, ikerId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
    }

    String paginaEquipo() throws Exception {
        return mockMvc.perform(get("/equipos/" + equipoId))
                .andReturn().getResponse().getContentAsString();
    }

    // COS 1 y 2: el líder ve los roles y el botón para hacer colaborador; al pulsarlo, el rol cambia
    @Test
    public void elLiderHaceColaboradorAUnMiembroDesdeLaPagina() throws Exception {
        crearEquipo();
        logear(nicoleId);

        String antes = paginaEquipo();
        assertThat(antes).contains("Rol", ">Líder<", ">Miembro<", "Hacer colaborador");
        assertThat(antes).doesNotContain(">Colaborador<");

        mockMvc.perform(post("/equipos/" + equipoId + "/colaboradores").param("usuarioId", anaId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#miembros-equipo"))
                .andExpect(flash().attribute("mensajeMiembros", "Rol de colaborador asignado"));

        String despues = paginaEquipo();
        assertThat(despues).contains(">Colaborador<", "Quitar colaborador");
    }

    // COS 3: un colaborador ve el desplegable de asignar y puede asignar tareas
    @Test
    public void unColaboradorVeElDesplegableYAsignaTareas() throws Exception {
        crearEquipo();
        equipoService.hacerColaborador(equipoId, nicoleId, anaId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        logear(anaId);

        assertThat(paginaEquipo()).contains("form-asignar");

        mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", ikerId.toString()))
                .andExpect(flash().attribute("mensajeTareas", "Tarea asignada a Iker"));
        assertThat(paginaEquipo()).contains("Asignada a Iker");
    }

    // COS 4: un miembro normal no ve el desplegable ni los botones, y no puede nombrar colaboradores a mano
    @Test
    public void unMiembroNormalNoPuedeAsignarNiNombrarColaboradores() throws Exception {
        crearEquipo();
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login");
        logear(ikerId);

        String html = paginaEquipo();
        assertThat(html).doesNotContain("form-asignar", "Hacer colaborador", "Quitar colaborador");
        assertThat(html).contains(">Miembro<");

        mockMvc.perform(post("/equipos/" + equipoId + "/colaboradores").param("usuarioId", anaId.toString()))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#miembros-equipo"))
                .andExpect(flash().attribute("errorMiembros", containsString("Solo el líder")));
        assertThat(equipoService.colaboradoresEquipo(equipoId)).isEmpty();
    }

    // COS 6: al quitar el rol, vuelve a ser miembro y ya no ve el desplegable
    @Test
    public void alQuitarElRolVuelveASerMiembro() throws Exception {
        crearEquipo();
        equipoService.hacerColaborador(equipoId, nicoleId, anaId);
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login");
        logear(nicoleId);

        mockMvc.perform(post("/equipos/" + equipoId + "/colaboradores/" + anaId + "/quitar"))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#miembros-equipo"))
                .andExpect(flash().attribute("mensajeMiembros", "Rol de colaborador quitado"));
        assertThat(paginaEquipo()).doesNotContain(">Colaborador<");

        logear(anaId);
        assertThat(paginaEquipo()).doesNotContain("form-asignar");
    }

    // COS 5: el error del servicio se muestra en la lista de miembros
    @Test
    public void elErrorAlNombrarAlLiderSeMuestraEnLaListaDeMiembros() throws Exception {
        crearEquipo();
        logear(nicoleId);

        mockMvc.perform(post("/equipos/" + equipoId + "/colaboradores").param("usuarioId", nicoleId.toString()))
                .andExpect(flash().attribute("errorMiembros", containsString("ya es el líder")));
    }

    // Sin sesión no se pueden gestionar los colaboradores: redirige al login
    @Test
    public void sinSesionNoSePuedenGestionarColaboradores() throws Exception {
        crearEquipo();
        when(managerUserSession.comprobarUsuarioLogeado()).thenThrow(new UsuarioNoLogeadoException());

        mockMvc.perform(post("/equipos/" + equipoId + "/colaboradores").param("usuarioId", anaId.toString()))
                .andExpect(redirectedUrl("/login"));
        assertThat(equipoService.colaboradoresEquipo(equipoId)).isEmpty();
    }
}
