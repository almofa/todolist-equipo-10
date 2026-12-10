package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Tarea;
import madstodolist.repository.TareaRepository;
import madstodolist.service.TareaService;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class TareaVencidaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Autowired
    private TareaRepository tareaRepository;

    @MockBean
    private ManagerUserSession managerUserSession;

    private Long addUsuarioLogeadoBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();
        when(managerUserSession.usuarioLogeado()).thenReturn(usuarioId);
        return usuarioId;
    }

    // Las fechas se fijan con el repositorio, porque el servicio no permite
    // una fecha de fin anterior a la de creación, que es hoy
    private Long addTareaBD(Long usuarioId, String titulo, LocalDate fechaFin) {
        Long tareaId = tareaService.nuevaTareaUsuario(usuarioId, titulo).getId();
        Tarea tarea = tareaRepository.findById(tareaId).get();
        tarea.setFechaInicio(LocalDate.now().minusDays(10));
        tarea.setFechaFin(fechaFin);
        tareaRepository.save(tarea);
        return tareaId;
    }

    private void comprobarAvisoVencida(String html, Long tareaId, boolean vencida) {
        String idTarjeta = "id=\"card-tarea-" + tareaId + "\"";
        int inicio = html.indexOf(idTarjeta);
        assertThat(inicio).isPositive();

        // La etiqueta de apertura de la tarjeta lleva la clase que la resalta
        String apertura = html.substring(html.lastIndexOf("<div", inicio), inicio);
        assertThat(apertura.contains("tarjeta-vencida")).isEqualTo(vencida);

        // El badge "Vencida" está oculto (d-none) si la tarea no está vencida
        int fin = html.indexOf("id=\"card-tarea-", inicio + 1);
        String tarjeta = html.substring(inicio, fin == -1 ? html.length() : fin);
        assertThat(tarjeta).containsPattern("badge-vencida[^>]*>Vencida<");
        assertThat(tarjeta.contains("badge-vencida d-none")).isEqualTo(!vencida);
    }

    @Test
    public void soloLasTareasVencidasMuestranElAvisoEnElTablero() throws Exception {
        // GIVEN
        // Un usuario con una tarea atrasada, otra atrasada pero completada,
        // otra que vence hoy y otra sin fecha de fin,

        Long usuarioId = addUsuarioLogeadoBD();
        LocalDate ayer = LocalDate.now().minusDays(1);
        Long atrasada = addTareaBD(usuarioId, "Entregar práctica 4", ayer);
        Long completada = addTareaBD(usuarioId, "Entregar práctica 3", ayer);
        tareaService.cambiarEstadoCompletada(completada);
        Long venceHoy = addTareaBD(usuarioId, "Entregar práctica 5", LocalDate.now());
        Long sinFecha = addTareaBD(usuarioId, "Leer apuntes", null);

        // WHEN
        // abrimos el tablero de tareas,

        String html = this.mockMvc.perform(get("/usuarios/" + usuarioId + "/tareas"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // THEN
        // solo la tarea atrasada sin completar muestra el badge y sale resaltada.

        comprobarAvisoVencida(html, atrasada, true);
        comprobarAvisoVencida(html, completada, false);
        comprobarAvisoVencida(html, venceHoy, false);
        comprobarAvisoVencida(html, sinFecha, false);
    }

    @Test
    public void moverUnaTareaDeColumnaIndicaSiEstaVencida() throws Exception {
        // GIVEN
        // Un usuario con una tarea atrasada sin completar,

        Long usuarioId = addUsuarioLogeadoBD();
        Long atrasada = addTareaBD(usuarioId, "Entregar práctica 4", LocalDate.now().minusDays(1));
        String url = "/tareas/" + atrasada + "/estado-kanban";

        // WHEN, THEN
        // al moverla a "Hechas" deja de estar vencida,

        this.mockMvc.perform(post(url).param("columna", "HECHAS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vencida").value(false));

        // y al devolverla a "Pendientes" vuelve a estarlo.

        this.mockMvc.perform(post(url).param("columna", "PENDIENTES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vencida").value(true));
    }
}
