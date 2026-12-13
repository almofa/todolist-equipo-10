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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class FiltroEtiquetaWebTest {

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

    // Devuelve el HTML del listado de tareas, con los parámetros indicados
    private String listado(Long usuarioId, String parametros) throws Exception {
        return this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas" + parametros))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    public void listadoTareasSeFiltraConElSelectorDeEtiquetas() throws Exception {
        // GIVEN
        // Un usuario logeado con una etiqueta asignada solo a una de sus dos tareas,
        // y otro usuario con su propia etiqueta,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData barrer = tareaService.nuevaTareaUsuario(usuarioId, "Barrer");
        tareaService.nuevaTareaUsuario(usuarioId, "Estudiar");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        etiquetaService.asignarEtiquetaATarea(barrer.getId(), casa.getId());
        etiquetaService.nuevaEtiquetaUsuario(addUsuarioBD("otro@ua"), "Ajena", "#0000ff");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // sin filtro se ven todas las tareas y un selector solo con sus etiquetas,

        String sinFiltro = listado(usuarioId, "");
        assertThat(sinFiltro).contains("Barrer", "Estudiar", "id=\"filtroEtiqueta\"").doesNotContain("Ajena");
        assertThat(sinFiltro).containsPattern("<option value=\"" + casa.getId() + "\"[^>]*>Casa</option>");

        // y al elegir la etiqueta solo se ven sus tareas, queda seleccionada
        // y aparece el botón para limpiar los filtros.

        String filtrado = listado(usuarioId, "?etiqueta=" + casa.getId());
        assertThat(filtrado).contains("Barrer").doesNotContain("Estudiar");
        assertThat(filtrado).containsPattern("<option value=\"" + casa.getId() + "\"\\s+selected=\"selected\">Casa</option>");
        assertThat(sinFiltro).containsPattern("id=\"btnLimpiarFiltros\"[^>]*display:none");
        assertThat(filtrado).doesNotContainPattern("id=\"btnLimpiarFiltros\"[^>]*display:none");
    }

    @Test
    public void pulsarElBadgeDeUnaEtiquetaAplicaElFiltroYMantieneLosDemas() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea etiquetada,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData barrer = tareaService.nuevaTareaUsuario(usuarioId, "Barrer", "ALTA", "FACIL");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        etiquetaService.asignarEtiquetaATarea(barrer.getId(), casa.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // ve el listado con otros filtros aplicados,

        String html = listado(usuarioId, "?estado=pendientes&prioridad=ALTA&dificultad=FACIL&orden=PRIORIDAD");

        // THEN
        // el badge es un enlace que añade la etiqueta a esos filtros.

        assertThat(html).containsPattern("<a [^>]*href=\"/usuarios/" + usuarioId
                + "/tareas\\?estado=pendientes&amp;prioridad=ALTA&amp;dificultad=FACIL&amp;etiqueta=" + casa.getId()
                + "&amp;orden=PRIORIDAD\"[^>]*>Casa</a>");
    }

    @Test
    public void lasPestanasYLosContadoresTienenEnCuentaLaEtiqueta() throws Exception {
        // GIVEN
        // Un usuario logeado con dos tareas etiquetadas, una de ellas completada, y otra sin etiqueta,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData barrer = tareaService.nuevaTareaUsuario(usuarioId, "Barrer");
        TareaData fregar = tareaService.nuevaTareaUsuario(usuarioId, "Fregar");
        tareaService.nuevaTareaUsuario(usuarioId, "Estudiar");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        etiquetaService.asignarEtiquetaATarea(barrer.getId(), casa.getId());
        etiquetaService.asignarEtiquetaATarea(fregar.getId(), casa.getId());
        tareaService.cambiarEstadoCompletada(fregar.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN
        // filtra por la etiqueta,

        String html = listado(usuarioId, "?etiqueta=" + casa.getId());

        // THEN
        // los contadores solo incluyen sus tareas,

        assertThat(html).contains("Todas (2)", "Pendientes (1)", "Completadas (1)");

        // y cada pestaña conserva la etiqueta.

        for (String estado : new String[]{"todas", "pendientes", "completadas"}) {
            assertThat(html).containsPattern("id=\"tab-" + estado + "\"[^>]*etiqueta=" + casa.getId() + "&amp;");
        }
    }

    @Test
    public void completarUnaTareaMantieneElFiltroDeEtiqueta() throws Exception {
        // GIVEN
        // Un usuario logeado que ve sus tareas filtradas por una etiqueta,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData barrer = tareaService.nuevaTareaUsuario(usuarioId, "Barrer");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        etiquetaService.asignarEtiquetaATarea(barrer.getId(), casa.getId());
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        assertThat(listado(usuarioId, "?etiqueta=" + casa.getId()))
                .contains("<input type=\"hidden\" name=\"etiqueta\" value=\"" + casa.getId() + "\"");

        // WHEN, THEN
        // al completar una tarea vuelve al listado con el mismo filtro.

        this.mockMvc.perform(post("/tareas/" + barrer.getId() + "/completar")
                        .param("etiqueta", casa.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas?estado=todas&etiqueta=" + casa.getId()));
    }

    @Test
    public void unaEtiquetaNoValidaSeIgnoraYSeVenTodasLasTareas() throws Exception {
        // GIVEN
        // Un usuario logeado con una tarea, y una etiqueta de otro usuario,

        Long usuarioId = addUsuarioBD("user@ua");
        TareaData barrer = tareaService.nuevaTareaUsuario(usuarioId, "Barrer");
        EtiquetaData ajena = etiquetaService.nuevaEtiquetaUsuario(addUsuarioBD("otro@ua"), "Ajena", "#28a745");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN, THEN
        // al filtrar por una etiqueta ajena, inexistente, vacía o que no es un número
        // ve todas sus tareas, sin ningún filtro aplicado,

        for (String etiqueta : new String[]{ajena.getId().toString(), "9999", "", "abc"}) {
            String html = listado(usuarioId, "?etiqueta=" + etiqueta);
            assertThat(html).contains("Barrer");
            assertThat(html).containsPattern("id=\"btnLimpiarFiltros\"[^>]*display:none");
        }

        // y al completar una tarea tampoco se conserva.

        this.mockMvc.perform(post("/tareas/" + barrer.getId() + "/completar").param("etiqueta", "abc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas?estado=todas"));
    }
}
