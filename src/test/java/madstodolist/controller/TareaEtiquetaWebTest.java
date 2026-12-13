package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EtiquetaService;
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
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaEtiquetaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private EtiquetaService etiquetaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Long addUsuarioBD(String email) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void formEditarTareaMuestraLasEtiquetasDelUsuarioYMarcaLasDeLaTarea() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea etiquetada como "Universidad" y otra etiqueta "Casa",
        // y otro usuario con su propia etiqueta,

        Long usuarioId = addUsuarioBD("user@ua");
        Long otroUsuarioId = addUsuarioBD("otro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Trabajo", "#0000ff");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // el formulario de edición muestra sus etiquetas como checkboxes,
        // con la de la tarea marcada, y no muestra las de otro usuario.

        String html = this.mockMvc.perform(get("/tareas/" + tarea.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Universidad"),
                        containsString("Casa"),
                        containsString("name=\"idsEtiquetas\""),
                        not(containsString("Trabajo")))))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).containsPattern("value=\"" + universidad.getId() + "\"[^>]*checked");
        assertThat(html).doesNotContainPattern("value=\"" + casa.getId() + "\"[^>]*checked");
    }

    @Test
    public void editarTareaGuardaLasEtiquetasSeleccionadas() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea etiquetada como "Universidad" y otra etiqueta "Casa",

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#00ff00");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // enviamos el formulario de edición seleccionando solo "Casa",

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Práctica 5")
                        .param("prioridad", "MEDIA")
                        .param("dificultad", "MEDIA")
                        .param("idsEtiquetas", casa.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        // THEN
        // la tarea queda solo con la etiqueta "Casa".

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId()))
                .extracting(EtiquetaData::getNombre).containsExactly("Casa");
    }

    @Test
    public void editarTareaSinSeleccionarEtiquetasLasQuitaTodas() throws Exception {
        Long usuarioId = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Práctica 5")
                        .param("prioridad", "MEDIA")
                        .param("dificultad", "MEDIA"))
                .andExpect(status().is3xxRedirection());

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void editarTareaConEtiquetaDeOtroUsuarioMuestraErrorYNoModificaLaTarea() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea y una etiqueta de otro usuario,

        Long usuarioId = addUsuarioBD("user@ua");
        Long otroUsuarioId = addUsuarioBD("otro@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5", "MEDIA", "MEDIA");
        EtiquetaData ajena = etiquetaService.nuevaEtiquetaUsuario(otroUsuarioId, "Trabajo", "#0000ff");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // se manipula el formulario para enviar esa etiqueta junto con otros cambios,

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Título cambiado")
                        .param("prioridad", "ALTA")
                        .param("dificultad", "DIFICIL")
                        .param("idsEtiquetas", ajena.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attributeCount(1));

        // THEN
        // no se guarda ninguno de los cambios.

        TareaData tareaBD = tareaService.findById(tarea.getId());
        assertThat(tareaBD.getTitulo()).isEqualTo("Práctica 5");
        assertThat(tareaBD.getPrioridad()).isEqualTo("MEDIA");
        assertThat(tareaBD.getDificultad()).isEqualTo("MEDIA");
        assertThat(tareaBD.getEtiquetas()).isEmpty();
    }

    @Test
    public void editarTareaConDatosNoValidosNoCambiaSusEtiquetas() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea sin etiquetas y una etiqueta propia,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // se envía la etiqueta con una prioridad que no existe,

        this.mockMvc.perform(post("/tareas/" + tarea.getId() + "/editar")
                        .param("titulo", "Práctica 5")
                        .param("prioridad", "CRITICA")
                        .param("dificultad", "MEDIA")
                        .param("idsEtiquetas", universidad.getId().toString()))
                .andExpect(status().isBadRequest());

        // THEN
        // la tarea sigue sin etiquetas.

        assertThat(etiquetaService.etiquetasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void listadoTareasMuestraLasEtiquetasComoBadgesDeColor() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea etiquetada como "Universidad" y "Urgente",
        // y otra tarea sin etiquetas,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        tareaService.nuevaTareaUsuario(usuarioId, "Comprar pan");
        EtiquetaData universidad = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");
        EtiquetaData urgente = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Urgente", "#ffa500");
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), universidad.getId());
        etiquetaService.asignarEtiquetaATarea(tarea.getId(), urgente.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // abrimos el listado (tablero Kanban) de tareas,

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // THEN
        // la tarjeta de la tarea muestra sus dos etiquetas con su nombre y su color,
        // y solo aparecen esos dos badges de etiqueta.

        assertThat(html).contains("Universidad", "Urgente",
                "background-color:#ff0000", "background-color:#ffa500");
        assertThat(html.split("badge-etiqueta", -1).length - 1).isEqualTo(2);
    }

    @Test
    public void formEditarTareaMuestraElMenuDelUsuarioLogeado() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 5");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // el formulario de edición muestra el menú de usuario logeado, no el de Login y Registro.

        this.mockMvc.perform(get("/tareas/" + tarea.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Cerrar sesión"),
                        not(containsString("href=\"/registro\"")))));
    }
}
