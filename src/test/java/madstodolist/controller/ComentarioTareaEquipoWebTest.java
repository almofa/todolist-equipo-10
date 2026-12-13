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

// Tests web de la historia 010: comentarios en las tareas de equipo
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ComentarioTareaEquipoWebTest {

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

    private Long nicoleId;
    private Long anaId;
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

    // Equipo "Proyecto Backend" con Nicole y Ana, y una tarea asignada a Ana
    void crearEquipoConTarea() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        anaId = addUsuario("ana@ua", "Ana");
        equipoId = equipoService.crearEquipo("Proyecto Backend").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
        tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Preparar la base de datos").getId();
        tareaEquipoService.asignarTareaEquipo(tareaId, nicoleId, anaId);
    }

    String urlTarea() {
        return "/equipos/" + equipoId + "/tareas/" + tareaId;
    }

    // COS 1: el título de la tarea en la página del equipo enlaza a su detalle
    @Test
    public void elTituloDeLaTareaEnlazaASuDetalle() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("href=\"" + urlTarea() + "\"")));
    }

    // COS 1: la página de detalle muestra título, equipo, asignación y estado
    @Test
    public void laPaginaDeDetalleMuestraLosDatosDeLaTarea() throws Exception {
        crearEquipoConTarea();
        logear(nicoleId);

        mockMvc.perform(get(urlTarea()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Preparar la base de datos"),
                        containsString("Proyecto Backend"),
                        containsString("Asignada a Ana"),
                        containsString("Pendiente"),
                        // El botón «Volver al equipo» lleva a la sección de tareas del equipo
                        containsString("href=\"/equipos/" + equipoId + "#tareas-equipo\""))));
    }

    // COS 9: si no hay comentarios se indica
    @Test
    public void sinComentariosSeIndica() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        mockMvc.perform(get(urlTarea()))
                .andExpect(content().string(allOf(
                        containsString("Comentarios (0)"),
                        containsString("Todavía no hay comentarios"))));
    }

    // COS 2: comentar redirige a la tarea con mensaje y el comentario aparece con autor y fecha
    @Test
    public void comentarUnaTareaMuestraElComentarioConAutorYFecha() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        mockMvc.perform(post(urlTarea() + "/comentarios").param("texto", "He creado las tablas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlTarea() + "#comentarios"))
                .andExpect(flash().attribute("mensajeComentario", "Comentario añadido"));

        String fecha = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        mockMvc.perform(get(urlTarea()))
                .andExpect(content().string(allOf(
                        containsString("Comentarios (1)"),
                        containsString("He creado las tablas"),
                        containsString(">Ana<"),
                        containsString(fecha))));
    }

    // COS 3 y 4: otro miembro ve los comentarios, del más antiguo al más reciente
    @Test
    public void otroMiembroVeLaConversacionEnOrden() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Primer comentario");
        tareaEquipoService.comentarTareaEquipo(tareaId, nicoleId, "Segundo comentario");
        logear(nicoleId);

        String html = mockMvc.perform(get(urlTarea()))
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Comentarios (2)");
        assertThat(html.indexOf("Primer comentario")).isLessThan(html.indexOf("Segundo comentario"));
    }

    // COS 5: la página del equipo muestra el número de comentarios de cada tarea
    @Test
    public void laPaginaDelEquipoMuestraElNumeroDeComentarios() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Uno");
        tareaEquipoService.comentarTareaEquipo(tareaId, nicoleId, "Dos");
        logear(anaId);

        mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("💬 2")));
    }

    // COS 6: un comentario vacío o demasiado largo muestra un error y no se guarda
    @Test
    public void unComentarioVacioODemasiadoLargoMuestraErrorYNoSeGuarda() throws Exception {
        crearEquipoConTarea();
        logear(anaId);
        String texto501 = new String(new char[501]).replace('\0', 'a');

        mockMvc.perform(post(urlTarea() + "/comentarios").param("texto", "   "))
                .andExpect(redirectedUrl(urlTarea() + "#comentarios"))
                .andExpect(flash().attribute("errorComentario", containsString("vacío")));
        mockMvc.perform(post(urlTarea() + "/comentarios").param("texto", texto501))
                .andExpect(redirectedUrl(urlTarea() + "#comentarios"))
                .andExpect(flash().attribute("errorComentario", containsString("500")));

        assertThat(tareaEquipoService.comentariosTareaEquipo(tareaId, anaId)).isEmpty();
    }

    // El mensaje de error se muestra dentro de la página de la tarea
    @Test
    public void elErrorDelComentarioSeMuestraEnLaPaginaDeLaTarea() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        mockMvc.perform(get(urlTarea()).flashAttr("errorComentario", "El comentario no puede estar vacío"))
                .andExpect(content().string(containsString("El comentario no puede estar vacío")));
    }

    // COS 7: quien no es miembro no ve el detalle ni puede comentar, aunque mande la petición a mano
    @Test
    public void unUsuarioQueNoEsMiembroNoVeElDetalleNiPuedeComentar() throws Exception {
        crearEquipoConTarea();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Comentario interno");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        logear(ajenoId);

        mockMvc.perform(get(urlTarea()))
                .andExpect(redirectedUrl("/equipos/" + equipoId))
                .andExpect(flash().attribute("errorTareas", containsString("no pertenece al equipo")));
        mockMvc.perform(post(urlTarea() + "/comentarios").param("texto", "Intruso"))
                .andExpect(redirectedUrl("/equipos/" + equipoId))
                .andExpect(flash().attribute("errorTareas", containsString("no pertenece al equipo")));

        assertThat(tareaEquipoService.comentariosTareaEquipo(tareaId, anaId)).hasSize(1);
    }

    // Una URL con otro equipo redirige a la URL correcta de la tarea
    @Test
    public void unaUrlConOtroEquipoRedirigeALaUrlCorrecta() throws Exception {
        crearEquipoConTarea();
        Long otroEquipoId = equipoService.crearEquipo("Otro equipo").getId();
        logear(anaId);

        mockMvc.perform(get("/equipos/" + otroEquipoId + "/tareas/" + tareaId))
                .andExpect(redirectedUrl(urlTarea()));
    }

    // Una tarea que no existe vuelve al equipo con un error
    @Test
    public void unaTareaQueNoExisteVuelveAlEquipoConError() throws Exception {
        crearEquipoConTarea();
        logear(anaId);

        mockMvc.perform(get("/equipos/" + equipoId + "/tareas/999"))
                .andExpect(redirectedUrl("/equipos/" + equipoId))
                .andExpect(flash().attribute("errorTareas", containsString("No existe la tarea")));
    }

    // Sin login se redirige al login
    @Test
    public void sinLoginNoSePuedeVerNiComentar() throws Exception {
        crearEquipoConTarea();
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado();

        mockMvc.perform(get(urlTarea())).andExpect(redirectedUrl("/login"));
        mockMvc.perform(post(urlTarea() + "/comentarios").param("texto", "Hola"))
                .andExpect(redirectedUrl("/login"));
    }
}
