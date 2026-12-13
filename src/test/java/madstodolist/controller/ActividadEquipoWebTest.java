package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests web de la historia 011: actividad reciente del equipo
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class ActividadEquipoWebTest {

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
        equipoId = equipoService.crearEquipo("Proyecto Backend").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        equipoService.asignarLiderInicial(equipoId, nicoleId);
    }

    String paginaEquipo() throws Exception {
        return mockMvc.perform(get("/equipos/" + equipoId))
                .andReturn().getResponse().getContentAsString();
    }

    // COS 10: sin actividad se indica
    @Test
    public void unEquipoSinActividadLoIndica() throws Exception {
        crearEquipo();
        logear(anaId);

        mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(allOf(
                        containsString("Actividad reciente"),
                        containsString("Todavía no hay actividad en este equipo"))));
    }

    // COS 1: crear una tarea desde la página aparece con autor, acción y fecha
    @Test
    public void crearUnaTareaDesdeLaPaginaApareceEnLaActividad() throws Exception {
        crearEquipo();
        logear(anaId);

        mockMvc.perform(post("/equipos/" + equipoId + "/tareas").param("titulo", "Diseñar el login"));

        String hoy = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String html = paginaEquipo();
        assertThat(html).contains("Ana</strong>");
        assertThat(html).contains("creó la tarea «Diseñar el login»");
        assertThat(html).contains(hoy);
        assertThat(html).doesNotContain("Todavía no hay actividad");
    }

    // COS 2, 3, 4, 5 y 7: las acciones hechas desde las páginas aparecen de la más reciente a la más antigua
    @Test
    public void lasAccionesDesdeLasPaginasAparecenEnOrden() throws Exception {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        String base = "/equipos/" + equipoId + "/tareas/" + tareaId;

        logear(nicoleId);
        mockMvc.perform(post(base + "/asignar").param("usuarioId", anaId.toString()));
        logear(anaId);
        mockMvc.perform(post(base + "/mover").param("columna", "EN_CURSO"));
        mockMvc.perform(post(base + "/comentarios").param("texto", "Ya casi está"));
        mockMvc.perform(post(base + "/estado"));

        String html = paginaEquipo();
        int completo = html.indexOf("completó la tarea «Diseñar el login»");
        int comento = html.indexOf("comentó la tarea «Diseñar el login»");
        int movio = html.indexOf("movió la tarea «Diseñar el login» a En curso");
        int asigno = html.indexOf("asignó la tarea «Diseñar el login» a Ana");
        int creo = html.indexOf("creó la tarea «Diseñar el login»");
        assertThat(completo).isPositive();
        assertThat(completo).isLessThan(comento);
        assertThat(comento).isLessThan(movio);
        assertThat(movio).isLessThan(asigno);
        assertThat(asigno).isLessThan(creo);
    }

    // COS 6: borrar una tarea aparece y lo anterior se sigue viendo
    @Test
    public void borrarUnaTareaApareceYLoAnteriorSeSigueViendo() throws Exception {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea temporal").getId();
        logear(anaId);

        mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/borrar"));

        String html = paginaEquipo();
        assertThat(html).contains("borró la tarea «Tarea temporal»");
        assertThat(html).contains("creó la tarea «Tarea temporal»");
    }

    // COS 8: un comentario vacío no aparece en la actividad
    @Test
    public void unaAccionQueFallaNoApareceEnLaActividad() throws Exception {
        crearEquipo();
        Long tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Diseñar el login").getId();
        logear(anaId);

        mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/comentarios").param("texto", "   "));

        assertThat(paginaEquipo()).doesNotContain("comentó la tarea");
    }

    // COS 9: quien no es miembro no ve la actividad
    @Test
    public void unUsuarioQueNoEsMiembroNoVeLaActividad() throws Exception {
        crearEquipo();
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Tarea secreta");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        logear(ajenoId);

        mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Actividad reciente"))))
                .andExpect(content().string(not(containsString("Tarea secreta"))));
    }

    // Un título con HTML se muestra como texto, sin ejecutarse
    @Test
    public void unTituloConHtmlSeMuestraComoTexto() throws Exception {
        crearEquipo();
        tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "<script>alert(1)</script>");
        logear(anaId);

        String html = paginaEquipo();
        assertThat(html).doesNotContain("«<script>alert(1)</script>»");
        assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
    }
}
