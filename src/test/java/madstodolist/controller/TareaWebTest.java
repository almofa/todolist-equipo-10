package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private UsuarioService usuarioService;

    @MockBean
    private ManagerUserSession managerUserSession;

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
    public void crearYEditarTareaConPrioridadDesdeWeb() throws Exception {
        // GIVEN
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // 1. El formulario de nueva tarea incluye el selector de prioridad
        this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas/nueva"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("name=\"prioridad\""),
                        containsString("value=\"ALTA\""),
                        containsString("value=\"MEDIA\""),
                        containsString("value=\"BAJA\"")
                )));

        // 2. Al enviar POST con prioridad ALTA, se crea con prioridad ALTA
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

        // 3. El formulario de edición preselecciona la prioridad actual (ALTA)
        this.mockMvc.perform(get("/tareas/" + tareaCreada.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"ALTA\" selected=\"selected\"")));

        // 4. Al editar y cambiar la prioridad a BAJA, se actualiza en BD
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
        // GIVEN: "Lavar coche" (MEDIA, pendiente), "Renovar DNI" (MEDIA, pendiente),
        // "Tarea urgente" (ALTA, pendiente) y "Tarea urgente hecha" (ALTA, completada)
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente", "ALTA");
        TareaData altaHecha = tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente hecha", "ALTA");
        tareaService.cambiarEstadoCompletada(altaHecha.getId());

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        String urlBase = "/usuarios/" + usuarioId + "/tareas";

        // WHEN & THEN: filtrar solo por prioridad=ALTA
        this.mockMvc.perform(get(urlBase).param("prioridad", "ALTA"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Tarea urgente"),
                        containsString("Tarea urgente hecha"),
                        not(containsString("Lavar coche")),
                        not(containsString("Renovar DNI"))
                )));

        // WHEN & THEN: combinar estado=pendientes y prioridad=ALTA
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
        // GIVEN
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        TareaData tareaAlta = tareaService.nuevaTareaUsuario(usuarioId, "Revisar PR", "ALTA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);

        // WHEN & THEN
        this.mockMvc.perform(post("/tareas/" + tareaAlta.getId() + "/completar")
                        .param("estado", "pendientes")
                        .param("prioridad", "ALTA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuarioId + "/tareas?estado=pendientes&prioridad=ALTA"));
    }

    @Test
    public void prioridadInvalidaMinusculasContadoresYRedireccionCodificada() throws Exception {
        // GIVEN: 2 tareas MEDIA pendientes ("Lavar coche", "Renovar DNI") y 1 tarea ALTA pendiente
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaMediaId = ids.get("tareaId");
        tareaService.nuevaTareaUsuario(usuarioId, "Tarea urgente", "ALTA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        String urlBase = "/usuarios/" + usuarioId + "/tareas";

        // 1. Prioridad desconocida en GET no devuelve 500, hace fallback a TODAS
        this.mockMvc.perform(get(urlBase).param("prioridad", "urgente"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Lavar coche"),
                        containsString("Tarea urgente")
                )));

        // 2. Prioridad en minúsculas (?prioridad=alta) selecciona "ALTA" y ajusta contadores
        this.mockMvc.perform(get(urlBase).param("prioridad", "alta"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("value=\"ALTA\" selected=\"selected\""),
                        containsString("Todas (1)"),
                        containsString("Pendientes (1)"),
                        containsString("Completadas (0)")
                )));

        // 3. POST con prioridad inválida en creación y edición devuelve 400 Bad Request
        this.mockMvc.perform(post("/usuarios/" + usuarioId + "/tareas/nueva")
                        .param("titulo", "Tarea manipulada")
                        .param("prioridad", "URGENTE"))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(post("/tareas/" + tareaMediaId + "/editar")
                        .param("titulo", "Tarea editada manipulada")
                        .param("prioridad", "URGENTE"))
                .andExpect(status().isBadRequest());

        // 4. Redirección al completar con caracteres especiales ({x}) codifica sin lanzar 500
        this.mockMvc.perform(post("/tareas/" + tareaMediaId + "/completar")
                        .param("estado", "todas&extra=1")
                        .param("prioridad", "{x}"))
                .andExpect(status().is3xxRedirection());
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
}