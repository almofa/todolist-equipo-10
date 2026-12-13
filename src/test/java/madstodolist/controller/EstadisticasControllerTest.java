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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/clean-db.sql")
public class EstadisticasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @MockBean
    private ManagerUserSession managerUserSession;

    @Test
    public void getEstadisticasMuestraVistaConDatosDelUsuario() throws Exception {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("stats.web@ua.es");
        usuario.setNombre("Ana Estadísticas");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);

        TareaData t1 = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea hecha", "ALTA");
        tareaService.cambiarEstadoCompletada(t1.getId());
        tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea pendiente", "MEDIA");

        when(managerUserSession.usuarioLogeado()).thenReturn(usuario.getId());

        mockMvc.perform(get("/usuarios/{id}/tareas/estadisticas", usuario.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("estadisticasTareas"))
                .andExpect(model().attributeExists("usuario", "estadisticas"))
                .andExpect(content().string(containsString("Estadísticas de progreso")))
                .andExpect(content().string(containsString("50%")));
    }

    @Test
    public void getEstadisticasOtroUsuarioDevuelveNoAutorizado() throws Exception {
        UsuarioData u1 = new UsuarioData();
        u1.setEmail("u1.stats@ua.es");
        u1.setPassword("1234");
        u1 = usuarioService.registrar(u1);

        UsuarioData u2 = new UsuarioData();
        u2.setEmail("u2.stats@ua.es");
        u2.setPassword("1234");
        u2 = usuarioService.registrar(u2);

        when(managerUserSession.usuarioLogeado()).thenReturn(u1.getId());

        mockMvc.perform(get("/usuarios/{id}/tareas/estadisticas", u2.getId()))
                .andExpect(status().is3xxRedirection());
    }
}