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

// Tests web de la historia 009: tablero Kanban del equipo
@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TableroEquipoWebTest {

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

    Long crearTarea(String titulo) {
        return tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, titulo).getId();
    }

    // Devuelve el trozo de HTML de una columna del tablero
    String columna(String html, String estado) {
        int inicio = html.indexOf("data-estado=\"" + estado + "\"");
        assertThat(inicio).as("columna " + estado).isPositive();
        int fin = html.indexOf("data-estado=\"", inicio + 1);
        return html.substring(inicio, fin == -1 ? html.length() : fin);
    }

    @Test
    public void laPaginaDelEquipoEnlazaAlTablero() throws Exception {
        crearEquipo();
        logear(anaId);

        // COS 1
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(allOf(
                        containsString("Ver tablero"),
                        containsString("href=\"/equipos/" + equipoId + "/tablero\""))));
    }

    @Test
    public void elTableroMuestraCadaTareaEnLaColumnaDeSuEstadoConSuContador() throws Exception {
        crearEquipo();
        crearTarea("Escribir los tests");
        crearTarea("Preparar la base de datos");
        Long enCurso = crearTarea("Diseñar el login");
        Long hecha = crearTarea("Configurar el servidor");
        tareaEquipoService.moverTareaEquipo(enCurso, nicoleId, "EN_CURSO");
        tareaEquipoService.moverTareaEquipo(hecha, nicoleId, "HECHA");
        logear(anaId);

        // COS 2
        String html = this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tablero de Proyecto Backend")))
                .andReturn().getResponse().getContentAsString();

        String pendiente = columna(html, "PENDIENTE");
        assertThat(pendiente).contains("Escribir los tests", "Preparar la base de datos", "class=\"contador\">2<");
        assertThat(columna(html, "EN_CURSO")).contains("Diseñar el login", "class=\"contador\">1<");
        String hechas = columna(html, "HECHA");
        assertThat(hechas).contains("Configurar el servidor", "class=\"contador\">1<", "completada");
    }

    @Test
    public void lasTarjetasMuestranAQuienEstanAsignadas() throws Exception {
        crearEquipo();
        Long deAna = crearTarea("Preparar la base de datos");
        Long deNicole = crearTarea("Diseñar el login");
        crearTarea("Escribir los tests");
        tareaEquipoService.asignarTareaEquipo(deAna, nicoleId, anaId);
        tareaEquipoService.asignarTareaEquipo(deNicole, nicoleId, nicoleId);
        logear(anaId);

        // COS 3: Ana ve a quién está asignada cada una y la suya resaltada
        this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andExpect(content().string(allOf(
                        containsString("Asignada a Ana"),
                        containsString("Asignada a Nicole"),
                        containsString("Sin asignar"),
                        containsString("asignada-a-mi"),
                        containsString("★ Asignada a ti"))));
    }

    @Test
    public void moverUnaTarjetaGuardaElCambio() throws Exception {
        crearEquipo();
        Long tareaId = crearTarea("Diseñar el login");
        logear(anaId);

        // COS 4: el JavaScript llama a /mover al soltar la tarjeta
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/mover").param("columna", "EN_CURSO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_CURSO"))
                .andExpect(jsonPath("$.completada").value(false));

        // Otro miembro abre el tablero y la ve en En curso
        logear(nicoleId);
        String html = this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andReturn().getResponse().getContentAsString();
        assertThat(columna(html, "EN_CURSO")).contains("Diseñar el login", "class=\"contador\">1<");
        assertThat(columna(html, "PENDIENTE")).doesNotContain("Diseñar el login").contains("class=\"contador\">0<");
    }

    @Test
    public void moverAHechaLaCompletaEnLaPaginaDelEquipo() throws Exception {
        crearEquipo();
        Long tareaId = crearTarea("Diseñar el login");
        logear(anaId);

        // COS 5
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/mover").param("columna", "HECHA"))
                .andExpect(jsonPath("$.completada").value(true));
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(containsString("badge badge-success ml-2\">Completada<")));

        // y al devolverla deja de estar completada
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/mover").param("columna", "PENDIENTE"))
                .andExpect(jsonPath("$.completada").value(false));
        this.mockMvc.perform(get("/equipos/" + equipoId))
                .andExpect(content().string(not(containsString("badge badge-success ml-2\">Completada<"))));
    }

    @Test
    public void elBotonDeCompletarMueveLaTareaEnElTablero() throws Exception {
        crearEquipo();
        Long tareaId = crearTarea("Diseñar el login");
        logear(anaId);

        // COS 6: ✓ en la página del equipo
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/estado"));
        String html = this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andReturn().getResponse().getContentAsString();
        assertThat(columna(html, "HECHA")).contains("Diseñar el login");
    }

    @Test
    public void unUsuarioQueNoEsMiembroNoVeNiMueveElTablero() throws Exception {
        crearEquipo();
        Long tareaId = crearTarea("Diseñar el login");
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        logear(ajenoId);

        // COS 7: no ve el tablero (vuelve a la página del equipo con un error)...
        this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andExpect(redirectedUrl("/equipos/" + equipoId))
                .andExpect(flash().attribute("errorTareas", containsString("no pertenece al equipo")));

        // ...ni puede mover tarjetas aunque envíe la petición a mano
        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/mover").param("columna", "HECHA"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", containsString("no pertenece al equipo")));
        assertThat(tareaEquipoService.tareasEquipo(equipoId, nicoleId).get(0).getEstado()).isEqualTo("PENDIENTE");
    }

    @Test
    public void moverAUnaColumnaQueNoExisteDevuelveError() throws Exception {
        crearEquipo();
        Long tareaId = crearTarea("Diseñar el login");
        logear(anaId);

        this.mockMvc.perform(post("/equipos/" + equipoId + "/tareas/" + tareaId + "/mover").param("columna", "ARCHIVADA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Estado no válido")));
    }

    @Test
    public void tableroDeUnEquipoSinTareasMuestraMensaje() throws Exception {
        crearEquipo();
        logear(anaId);

        // COS 8
        this.mockMvc.perform(get("/equipos/" + equipoId + "/tablero"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Este equipo todavía no tiene tareas")));
    }

    @Test
    public void sinLoginRedirigeALogin() throws Exception {
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado();

        this.mockMvc.perform(get("/equipos/1/tablero"))
                .andExpect(redirectedUrl("/login"));
    }
}
