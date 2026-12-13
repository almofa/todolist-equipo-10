package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.TareaEquipoService;
import madstodolist.service.TareaService;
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

// Tests web de la historia 007: tareas de equipo en la página de detalle del equipo
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private TareaEquipoService tareaEquipoService;

    @Autowired
    private TareaService tareaService;

    // Solo simulamos qué usuario está logeado
    @MockBean
    private ManagerUserSession managerUserSession;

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

    // Equipo con un miembro; devuelve el id del equipo
    Long addEquipoConMiembro(Long idUsuario) {
        Long equipoId = equipoService.crearEquipo("Proyecto Backend").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, idUsuario);
        return equipoId;
    }

    @Test
    public void miembroVeLasTareasDelEquipoConSuCreador() throws Exception {
        // GIVEN: dos miembros; Ana crea una tarea y Nicole entra en la página
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long anaId = addUsuario("ana@ua", "Ana");
        Long equipoId = addEquipoConMiembro(nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        tareaEquipoService.crearTareaEquipo(equipoId, anaId, "Preparar la base de datos");
        logear(nicoleId);

        // WHEN, THEN: ve la sección, la tarea y quién la creó (COS 1 y 2)
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tareas del equipo"),
                        containsString("Preparar la base de datos"),
                        containsString("creada por Ana"))));
    }

    @Test
    public void equipoSinTareasMuestraMensaje() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(nicoleId);

        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("Este equipo todavía no tiene tareas")));
    }

    @Test
    public void usuarioQueNoEsMiembroNoVeLasTareasDelEquipo() throws Exception {
        // GIVEN: el equipo tiene una tarea y entra un usuario que no es miembro
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long equipoId = addEquipoConMiembro(nicoleId);
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea secreta");
        logear(ajenoId);

        // WHEN, THEN: no ve la sección ni la tarea (COS 3)
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("id=\"tareas-equipo\"")),
                        not(containsString("Tarea secreta")))));
    }

    @Test
    public void miembroCreaTareaDelEquipo() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(nicoleId);

        // WHEN: envía el formulario
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas").param("titulo", "Diseñar el login"))
                // THEN: vuelve a la página del equipo con un mensaje (COS 1)
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("mensajeTareas", "Tarea añadida al equipo"));

        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(allOf(
                        containsString("Diseñar el login"),
                        containsString("creada por Nicole"))));
    }

    @Test
    public void usuarioQueNoEsMiembroNoPuedeCrearTareas() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(ajenoId);

        // WHEN: envía la petición a mano
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas").param("titulo", "Intrusa"))
                // THEN: recibe un error y la tarea no se crea (COS 3)
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attributeExists("errorTareas"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId)).isEmpty();
    }

    @Test
    public void crearTareaConTituloVacioMuestraError() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(nicoleId);

        // COS 4
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas").param("titulo", "   "))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("errorTareas", "El título de la tarea no puede estar vacío"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId)).isEmpty();
    }

    @Test
    public void miembroCompletaYVuelveAPendienteUnaTarea() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        logear(nicoleId);

        // WHEN: pulsa ✓ (COS 5)
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/estado"))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("mensajeTareas", "Tarea completada"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).isCompletada()).isTrue();

        // la página la muestra como completada
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("badge badge-success ml-2\">Completada<")));

        // y al pulsar ↺ vuelve a pendiente
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/estado"))
                .andExpect(flash().attribute("mensajeTareas", "Tarea marcada como pendiente"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).isCompletada()).isFalse();
    }

    @Test
    public void miembroBorraUnaTarea() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea a borrar").getId();
        logear(nicoleId);

        // COS 6
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/borrar"))
                .andExpect(redirectedUrl("/equipos/" + equipoId + "#tareas-equipo"))
                .andExpect(flash().attribute("mensajeTareas", "Tarea borrada del equipo"));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId)).isEmpty();
    }

    @Test
    public void usuarioQueNoEsMiembroNoPuedeCompletarNiBorrar() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long equipoId = addEquipoConMiembro(nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea").getId();
        logear(ajenoId);

        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/estado"))
                .andExpect(flash().attributeExists("errorTareas"));
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/borrar"))
                .andExpect(flash().attributeExists("errorTareas"));

        // La tarea sigue igual
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId))
                .hasSize(1)
                .allMatch(t -> !t.isCompletada());
    }

    @Test
    public void tareaDeEquipoNoApareceEnElListadoDeTareasPersonales() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        tareaService.nuevaTareaUsuario(nicoleId, "Tarea personal");
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea del equipo");
        logear(nicoleId);

        // COS 7
        this.mockMvc.perform(get("/usuarios/" + nicoleId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tarea personal"),
                        not(containsString("Tarea del equipo")))));
    }

    @Test
    public void crearTareaSinLoginRedirigeALogin() throws Exception {
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado();

        this.mockMvc.perform(post("/equipos/1/tareas").param("titulo", "Tarea"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void urlConOtroEquipoRedirigeAlEquipoRealDeLaTarea() throws Exception {
        // GIVEN: una tarea del equipo 1 y un equipo 2, y la usuaria es miembro de los dos
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipo1 = addEquipoConMiembro(nicoleId);
        Long equipo2 = equipoService.crearEquipo("Otro equipo").getId();
        equipoService.añadirUsuarioAEquipo(equipo2, nicoleId);
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipo1, nicoleId, "Tarea del equipo 1").getId();
        logear(nicoleId);

        // WHEN: se manipula la URL poniendo el equipo 2
        // THEN: siempre se vuelve a la página del equipo real de la tarea
        this.mockMvc.perform(post("/equipos/" + equipo2 + "/tareas/" + tareaId + "/estado"))
                .andExpect(redirectedUrl("/equipos/" + equipo1 + "#tareas-equipo"));
        this.mockMvc.perform(post("/equipos/" + equipo2 + "/tareas/" + tareaId + "/borrar"))
                .andExpect(redirectedUrl("/equipos/" + equipo1 + "#tareas-equipo"));
    }

    @Test
    public void elMensajeDeUnaAccionSeMuestraDentroDeLaSeccionDeTareas() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(nicoleId);

        // Al volver a la página tras una acción, el mensaje está dentro de la sección de tareas
        String html = this.mockMvc.perform(get("/equipos/" + equipoId).flashAttr("mensajeTareas", "Tarea añadida al equipo"))
                .andReturn().getResponse().getContentAsString();
        int seccion = html.indexOf("id=\"tareas-equipo\"");
        int mensaje = html.indexOf("Tarea añadida al equipo");
        int formulario = html.indexOf("tituloTareaEquipo");
        assertThat(seccion).isPositive();
        assertThat(mensaje).isGreaterThan(seccion).isLessThan(formulario);
    }

    @Test
    public void elErrorDeQuienNoEsMiembroSeMuestraArribaDeLaPagina() throws Exception {
        Long nicoleId = addUsuario("nicole@ua", "Nicole");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        Long equipoId = addEquipoConMiembro(nicoleId);
        logear(ajenoId);

        // No ve la sección de tareas, pero sí el error
        this.mockMvc.perform(get("/equipos/" + equipoId).flashAttr("errorTareas", "El usuario no pertenece al equipo"))
                .andExpect(content().string(allOf(
                        containsString("El usuario no pertenece al equipo"),
                        not(containsString("id=\"tareas-equipo\"")))));
    }
}
