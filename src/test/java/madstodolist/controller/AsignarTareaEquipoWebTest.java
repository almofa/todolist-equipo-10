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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 008: asignar tareas de equipo a miembros
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class AsignarTareaEquipoWebTest {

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
    private Long anaId;      // miembro
    private Long equipoId;
    private Long tareaId;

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

    // Equipo "Proyecto Backend" con Nicole como líder, Ana como miembro y una tarea sin asignar
    void crearEquipoConTarea() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        anaId = addUsuario("ana@ua", "Ana");
        equipoId = equipoService.crearEquipo("Proyecto Backend").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Preparar la base de datos").getId();
    }

    @Test
    public void tareaNuevaApareceSinAsignar() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        // COS 1
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("Sin asignar")));
    }

    @Test
    public void soloElLiderVeElDesplegableParaAsignar() throws Exception {
        crearEquipoConTarea();

        logear(nicoleId);
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(allOf(
                        containsString("form-asignar"),
                        containsString("action=\"/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar\""))));

        // COS 4: un miembro que no es líder no lo ve
        logear(anaId);
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(not(containsString("form-asignar"))));
    }

    @Test
    public void liderAsignaUnaTareaAUnMiembro() throws Exception {
        crearEquipoConTarea();
        logear(nicoleId);

        // COS 2
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", anaId.toString()))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("mensajeTareas", "Tarea asignada a Ana"));

        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("Asignada a Ana")));
    }

    @Test
    public void liderReasignaYDejaSinAsignar() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);
        logear(nicoleId);

        // COS 3: la reasigna a sí misma
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", nicoleId.toString()))
                .andExpect(flash().attribute("mensajeTareas", "Tarea asignada a Nicole"));
        assertThat(tareaEquipoService.tareasAsignadasUsuario(nicoleId)).hasSize(1);

        // y la deja sin asignar eligiendo la opción vacía
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", ""))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("mensajeTareas", "La tarea ha quedado sin asignar"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void miembroQueNoEsLiderNoPuedeAsignar() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        // COS 4: envía la petición a mano
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", anaId.toString()))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("errorTareas", "Solo el líder o un colaborador del equipo puede realizar esta acción"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, anaId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void noSePuedeAsignarAUnUsuarioDeFueraDelEquipo() throws Exception {
        crearEquipoConTarea();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        logear(nicoleId);

        // COS 5
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", ajenoId.toString()))
                .andExpect(flash().attribute("errorTareas", containsString("no pertenece al equipo")));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getAsignadoId()).isNull();
    }

    @Test
    public void laTareaAsignadaAlUsuarioSeResaltaComoAsignadaATi() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);

        // COS 6: Ana la ve resaltada...
        logear(anaId);
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("★ Asignada a ti")));

        // ...y Nicole no
        logear(nicoleId);
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(allOf(
                        not(containsString("★ Asignada a ti")),
                        containsString("Asignada a Ana"))));
    }

    @Test
    public void misTareasDeEquipoMuestraLasAsignadasAgrupadasPorEquipo() throws Exception {
        // GIVEN: Ana tiene asignadas tareas en dos equipos y hay otra asignada a Nicole
        crearEquipoConTarea();
        Long calidadId = equipoService.crearEquipo("Equipo de Calidad").getId();
        equipoService.añadirUsuarioAEquipo(calidadId, nicoleId);
        equipoService.añadirUsuarioAEquipo(calidadId, anaId);
        equipoService.asignarLiderInicial(calidadId, nicoleId);
        Long tareaCalidad = tareaEquipoService.crearTareaEquipo(calidadId, nicoleId, "Revisar los tests").getId();
        Long tareaDeNicole = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea de Nicole").getId();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(tareaCalidad, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(tareaDeNicole, nicoleId, nicoleId);
        logear(anaId);

        // WHEN, THEN: COS 7, ve sus dos tareas agrupadas por equipo (orden alfabético) y no la de Nicole
        String html = this.mockMvc.perform(get("/mis-tareas-equipo"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        stringContainsInOrder("Equipo de Calidad", "Revisar los tests",
                                "Proyecto Backend", "Preparar la base de datos"),
                        containsString("href=\"/equipos/" + equipoId + "\""),
                        not(containsString("Tarea de Nicole")))))
                .andReturn().getResponse().getContentAsString();
        assertThat(html.split("equipo-asignadas", -1).length - 1).isEqualTo(2);
    }

    @Test
    public void misTareasDeEquipoSinTareasMuestraMensaje() throws Exception {
        Long ikerId = addUsuario("iker@ua", "Iker");
        logear(ikerId);

        this.mockMvc.perform(get("/mis-tareas-equipo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tienes tareas de equipo asignadas")));
    }

    @Test
    public void elMenuEnlazaAMisTareasDeEquipo() throws Exception {
        Long ikerId = addUsuario("iker@ua", "Iker");
        logear(ikerId);

        this.mockMvc.perform(get("/equipos"))
                .andExpect(content().string(containsString("href=\"/mis-tareas-equipo\"")));
    }

    @Test
    public void alSalirDelEquipoSusTareasDejanDeEstarAsignadas() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);
        logear(anaId);

        // COS 8: Ana pulsa «Salir» del equipo
        this.mockMvc.perform(post("/equipos/" + equipoId + "/exit"))
                .andExpect(status().is3xxRedirection());

        this.mockMvc.perform(get("/mis-tareas-equipo"))
                .andExpect(content().string(containsString("No tienes tareas de equipo asignadas")));
    }

    @Test
    public void urlConOtroEquipoRedirigeAlEquipoRealDeLaTarea() throws Exception {
        crearEquipoConTarea();
        Long otroEquipo = equipoService.crearEquipo("Otro").getId();
        logear(nicoleId);

        this.mockMvc.perform(post("/equipos/" + otroEquipo + "/tareas/" + tareaId + "/asignar")
                        .param("usuarioId", anaId.toString()))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"));
    }

    @Test
    public void sinLoginRedirigeALogin() throws Exception {
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado();

        this.mockMvc.perform(get("/mis-tareas-equipo"))
                .andExpect(redirectedUrl("/login"));
        this.mockMvc.perform(post("/equipos/1/tareas/1/asignar").param("usuarioId", "1"))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void misTareasDeEquipoConUnUsuarioQueYaNoExisteRedirigeALogin() throws Exception {
        // La sesión apunta a un usuario que no existe (por ejemplo, borrado)
        logear(999L);

        this.mockMvc.perform(get("/mis-tareas-equipo"))
                .andExpect(redirectedUrl("/login"));
    }
}
