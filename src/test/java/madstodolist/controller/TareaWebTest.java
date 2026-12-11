package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.GeneradorTareasIAService;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaWebTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void configurarPropiedadesTest(DynamicPropertyRegistry registry) {
        Path envTemporal = tempDir.resolve(".env.test");
        registry.add("ia.env.file", () -> envTemporal.toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private GeneradorTareasIAService generadorTareasIAService;

    @MockBean
    private ManagerUserSession managerUserSession;

    @AfterEach
    void limpiarEstadoIa() {
        generadorTareasIAService.configurarApiKey("");
    }

    Map<String, Long> addUsuarioTareasBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Lavar coche");
        tareaService.nuevaTareaUsuario(usuario.getId(), "Renovar DNI");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuario.getId());
        ids.put("tareaId", tarea1.getId());
        return ids;
    }

    @Test
    public void listaTareas() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String url = "/usuarios/" + usuarioId.toString() + "/tareas";

        this.mockMvc.perform(get(url))
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Renovar DNI")
                )));
    }

    @Test
    public void getNuevaTareaDevuelveForm() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlPeticion = "/usuarios/" + usuarioId.toString() + "/tareas/nueva";
        String urlAction = "action=\"/usuarios/" + usuarioId.toString() + "/tareas/nueva\"";

        this.mockMvc.perform(get(urlPeticion))
                .andExpect(content().string(allOf(
                        containsString("form method=\"post\""),
                        containsString(urlAction)
                )));
    }

    @Test
    public void postNuevaTareaDevuelveRedirectYAñadeTarea() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlPost = "/usuarios/" + usuarioId.toString() + "/tareas/nueva";
        String urlRedirect = "/usuarios/" + usuarioId.toString() + "/tareas";

        this.mockMvc.perform(post(urlPost)
                        .param("titulo", "Estudiar examen MADS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect));

        this.mockMvc.perform(get(urlRedirect))
                .andExpect(content().string(containsString("Estudiar examen MADS")));
    }

    @Test
    public void deleteTareaDevuelveOKyBorraTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlDelete = "/tareas/" + tareaLavarCocheId.toString();

        this.mockMvc.perform(delete(urlDelete))
                .andExpect(status().isOk());

        String urlListado = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlListado))
                .andExpect(content().string(
                        allOf(not(containsString("Lavar coche")),
                                containsString("Renovar DNI"))));
    }

    @Test
    public void editarTareaActualizaLaTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlEditar = "/tareas/" + tareaLavarCocheId + "/editar";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(post(urlEditar)
                        .param("titulo", "Limpiar cristales coche"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect));

        String urlListado = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlListado))
                .andExpect(content().string(containsString("Limpiar cristales coche")));
    }

    @Test
    public void cambiarEstadoCompletadaTareaRedirigeYActualizaEstado() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlCompletar = "/tareas/" + tareaId + "/completar";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas?estado=todas";

        this.mockMvc.perform(post(urlCompletar))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect))
                .andExpect(flash().attribute("mensaje", "Estado de la tarea actualizado"));

        assertThat(tareaService.findById(tareaId).isCompletada()).isTrue();
    }

    @Test
    public void filtrarTareasPorEstadoMuestraSoloLasCorrespondientes() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaLavarCocheId = ids.get("tareaId");

        tareaService.cambiarEstadoCompletada(tareaLavarCocheId);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlBase = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlBase).param("estado", "pendientes"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Renovar DNI"),
                        not(containsString("Lavar coche"))
                )));

        this.mockMvc.perform(get(urlBase).param("estado", "completadas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        not(containsString("Renovar DNI"))
                )));

        this.mockMvc.perform(get(urlBase).param("estado", "todas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Renovar DNI")
                )));
    }

    @Test
    public void usuarioNoPropietarioNoPuedeCambiarEstadoTarea() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId + 99);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/completar"))
                .andExpect(status().is3xxRedirection());

        assertThat(tareaService.findById(tareaId).isCompletada()).isFalse();
    }

    @Test
    public void listaTareasMuestraContadorPendientesYCompletadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.cambiarEstadoCompletada(ids.get("tareaId"));
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(content().string(allOf(
                        containsString("Todas (2)"),
                        containsString("Pendientes (1)"),
                        containsString("Completadas (1)"))));
    }

    @Test
    public void actualizarProgresoRedirigeYMuestraMensajeFlash() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaId + "/progreso")
                        .param("progreso", "75"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(flash().attributeExists("mensaje"));
    }

    @Test
    public void actualizarProgresoTareaInexistenteRedirigeConError() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/999999/progreso")
                        .param("progreso", "50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    public void crearYEditarTareaConPrioridadDesdeWeb() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("name=\"prioridad\""),
                        containsString("value=\"ALTA\""),
                        containsString("value=\"MEDIA\""),
                        containsString("value=\"BAJA\"")
                )));

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Preparar demo")
                        .param("prioridad", "ALTA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        TareaData tareaCreada = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> "Preparar demo".equals(t.getTitulo()))
                .findFirst()
                .orElse(null);
        assertThat(tareaCreada).isNotNull();
        assertThat(tareaCreada.getPrioridad()).isEqualTo("ALTA");

        this.mockMvc.perform(get("/tareas/" + tareaCreada.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"ALTA\" selected=\"selected\"")));

        this.mockMvc.perform(post("/tareas/" + tareaCreada.getId() + "/editar")
                        .param("titulo", "Preparar demo final")
                        .param("prioridad", "BAJA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"));

        TareaData tareaEditada = tareaService.findById(tareaCreada.getId());
        assertThat(tareaEditada.getTitulo()).isEqualTo("Preparar demo final");
        assertThat(tareaEditada.getPrioridad()).isEqualTo("BAJA");
    }

    @Test
    public void filtrarTareasPorPrioridadYEstadoEnListadoWeb() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente", "ALTA");
        TareaData altaHecha = tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente hecha", "ALTA");
        tareaService.cambiarEstadoCompletada(altaHecha.getId());

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        String urlBase = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlBase).param("prioridad", "ALTA"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tarea urgente"),
                        containsString("Tarea urgente hecha"),
                        not(containsString("Lavar coche")),
                        not(containsString("Renovar DNI"))
                )));

        this.mockMvc.perform(get(urlBase)
                        .param("estado", "pendientes")
                        .param("prioridad", "ALTA"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tarea urgente"),
                        not(containsString("Tarea urgente hecha")),
                        not(containsString("Lavar coche"))
                )));
    }

    @Test
    public void cambiarEstadoMantieneFiltroDePrioridadActivo() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tareaAlta = tareaService.nuevaTareaUsuario(usuarioId, "Revisar PR", "ALTA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/tareas/" + tareaAlta.getId() + "/completar")
                        .param("estado", "pendientes")
                        .param("prioridad", "ALTA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas?estado=pendientes&prioridad=ALTA"));
    }

    @Test
    public void prioridadInvalidaMinusculasContadoresYRedireccionCodificada() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaMediaId = ids.get("tareaId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente", "ALTA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        String urlBase = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(get(urlBase).param("prioridad", "urgente"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Tarea urgente")
                )));

        this.mockMvc.perform(get(urlBase).param("prioridad", "alta"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("value=\"ALTA\" selected=\"selected\""),
                        containsString("Todas (1)"),
                        containsString("Pendientes (1)"),
                        containsString("Completadas (0)")
                )));

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea manipulada")
                        .param("prioridad", "URGENTE"))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(post("/tareas/" + tareaMediaId + "/editar")
                        .param("titulo", "Tarea editada manipulada")
                        .param("prioridad", "URGENTE"))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(post("/tareas/" + tareaMediaId + "/completar")
                        .param("estado", "todas&extra=1")
                        .param("prioridad", "{x}"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    public void crearYEditarTareaConDificultadEnWeb() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"dificultad\"")))
                .andExpect(content().string(containsString("Difícil (3 pts)")));

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea compleja")
                        .param("prioridad", "ALTA")
                        .param("dificultad", "DIFICIL"))
                .andExpect(status().is3xxRedirection());

        TareaData creada = tareaService.allTareasUsuario(usuarioId).stream()
                .filter(t -> "Tarea compleja".equals(t.getTitulo()))
                .findFirst()
                .orElseThrow(AssertionError::new);
        assertEquals("DIFICIL", creada.getDificultad());
        assertEquals(3, creada.getPuntosEsfuerzo());

        this.mockMvc.perform(get("/tareas/" + creada.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"dificultad\"")));

        this.mockMvc.perform(post("/tareas/" + creada.getId() + "/editar")
                        .param("titulo", "Tarea simplificada")
                        .param("prioridad", "BAJA")
                        .param("dificultad", "FACIL"))
                .andExpect(status().is3xxRedirection());

        TareaData editada = tareaService.findById(creada.getId());
        assertEquals("FACIL", editada.getDificultad());
        assertEquals(1, editada.getPuntosEsfuerzo());
    }

    @Test
    public void crearOEditarTareaConDificultadInvalidaDevuelveBadRequest() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea con dificultad inválida")
                        .param("dificultad", "EXTREMA"))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(post("/tareas/" + tareaId + "/editar")
                        .param("titulo", "Edición inválida")
                        .param("dificultad", "IMPOSIBLE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void crearTareaConIARedirigeYMuestraTareaEnListado() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlPost = "/usuarios/" + usuarioId + "/tareas/ia";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(post(urlPost)
                        .param("prompt", "Preparar presentación del sprint urgente"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect))
                .andExpect(flash().attributeExists("mensaje"));

        this.mockMvc.perform(get(urlRedirect))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Preparar presentación del sprint urgente")));
    }

    @Test
    public void crearTareaConIAPromptVacioRedirigeConErrorFlash() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        int tareasAntes = tareaService.allTareasUsuario(usuarioId).size();
        String urlPost = "/usuarios/" + usuarioId + "/tareas/ia";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(post(urlPost)
                        .param("prompt", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect))
                .andExpect(flash().attributeExists("error"));

        assertEquals(tareasAntes, tareaService.allTareasUsuario(usuarioId).size());
    }

    @Test
    public void crearTareaConIAUsuarioNoLogeadoRedirigeYNoCreaTarea() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId + 99);

        int tareasAntes = tareaService.allTareasUsuario(usuarioId).size();
        String urlPost = "/usuarios/" + usuarioId + "/tareas/ia";

        this.mockMvc.perform(post(urlPost)
                        .param("prompt", "Revisar documentación del proyecto"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeCount(0));

        assertEquals(tareasAntes, tareaService.allTareasUsuario(usuarioId).size());
    }

    @Test
    public void configurarApiKeyIARedirigeYMuestraMensajeFlash() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        String urlPost = "/usuarios/" + usuarioId + "/tareas/configurar-ia";
        String urlRedirect = "/usuarios/" + usuarioId + "/tareas";

        this.mockMvc.perform(post(urlPost)
                        .param("apiKey", "gsk_test_key_temporal"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(urlRedirect))
                .andExpect(flash().attributeExists("mensaje"));
    }

    @Test
    public void configurarApiKeyIAUsuarioNoLogeadoRedirigeSinMensaje() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId + 99);

        String urlPost = "/usuarios/" + usuarioId + "/tareas/configurar-ia";

        this.mockMvc.perform(post(urlPost)
                        .param("apiKey", "gsk_test_key_no_autorizada"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeCount(0));
    }

    @Test
    public void configurarApiKeyIAConSaltoLineaRechazaYNoInyecta() throws Exception {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        Path envTemporal = tempDir.resolve(".env.test");
        Files.write(envTemporal, "IA_API_KEY=inicial\n".getBytes(StandardCharsets.UTF_8));

        String payloadMalicioso = "clave_falsa\nspring.datasource.url=jdbc:h2:mem:hack";

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/configurar-ia")
                        .param("apiKey", payloadMalicioso))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(flash().attributeExists("error"));

        String contenidoEnv = new String(Files.readAllBytes(envTemporal), StandardCharsets.UTF_8);
        assertThat(contenidoEnv).doesNotContain("spring.datasource.url");
        assertThat(generadorTareasIAService.getApiKey()).isEmpty();
    }

    @Test
    public void verPapeleraYRestaurarTareaDesdeWeb() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId"); // "Lavar coche"
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // Descartamos la tarea mediante DELETE
        this.mockMvc.perform(delete("/tareas/" + tareaId))
                .andExpect(status().isOk());

        // En el tablero principal aparece el enlace con contador (1) y no está la tarjeta
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Papelera (<span>1</span>)"),
                        not(containsString("Lavar coche")),
                        containsString("Renovar DNI")
                )));

        // En la vista de papelera aparece la tarea descartada y el botón Restaurar
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/papelera"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Papelera de reciclaje"),
                        containsString("Lavar coche"),
                        containsString("Restaurar")
                )));

        // Restauramos la tarea
        this.mockMvc.perform(post("/tareas/" + tareaId + "/restaurar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/papelera"))
                .andExpect(flash().attribute("mensaje", "Tarea restaurada correctamente"));

        // La papelera queda vacía y la tarea vuelve al tablero principal
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/papelera"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La papelera está vacía.")));

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lavar coche")));
    }

    @Test
    public void vaciarPapeleraDesdeWebEliminaDefinitivamenteLasTareasDescartadas() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId"); // "Lavar coche"
        tareaService.moverAPapelera(tareaId);
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/papelera/vaciar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/papelera"))
                .andExpect(flash().attribute("mensaje", "Papelera vaciada correctamente"));

        assertThat(tareaService.findById(tareaId)).isNull();
        assertThat(tareaService.allTareasUsuario(usuarioId))
                .extracting(TareaData::getTitulo)
                .containsExactly("Renovar DNI");
    }

    @Test
    public void usuarioNoPropietarioNoPuedeVerRestaurarNiVaciarPapeleraAjena() throws Exception {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");
        tareaService.moverAPapelera(tareaId);

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId + 99);

        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/papelera"))
                .andExpect(status().is3xxRedirection());

        this.mockMvc.perform(post("/tareas/" + tareaId + "/restaurar"))
                .andExpect(status().is3xxRedirection());
        assertThat(tareaService.findById(tareaId).isEliminada()).isTrue();

        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/papelera/vaciar"))
                .andExpect(status().is3xxRedirection());
        assertThat(tareaService.listarTareasPapelera(usuarioId)).hasSize(1);
    }
}