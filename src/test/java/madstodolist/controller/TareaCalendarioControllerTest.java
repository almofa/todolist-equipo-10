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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
@Transactional
public class TareaCalendarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    @Test
    public void getCalendarioTareasDevuelveVistaCorrecta() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("calweb@ua.es");
        usuario.setNombre("Web Calendario");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);
        tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea en calendario", "MEDIA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        mockMvc.perform(get("/usuarios/{id}/tareas/calendario", usuario.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("calendarioTareas"))
                .andExpect(model().attributeExists("semanas", "tareas", "mesActual"));
    }

    @Test
    public void postActualizarFechasRedirigeAlCalendario() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("postfechas@ua.es");
        usuario.setNombre("Post Fechas");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);
        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea con fin", "ALTA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        mockMvc.perform(post("/tareas/{id}/fechas", tarea.getId())
                        .param("fechaFin", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId() + "/tareas/calendario"));
    }
}