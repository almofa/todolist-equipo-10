package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EtiquetaService;
import madstodolist.service.EtiquetaServiceException;
import madstodolist.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
public class EtiquetaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ManagerUserSession managerUserSession;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private EtiquetaService etiquetaService;

    private static final Long ID_USUARIO = 1L;

    @BeforeEach
    public void logearUsuario() {
        UsuarioData usuario = new UsuarioData();
        usuario.setId(ID_USUARIO);
        usuario.setEmail("user@ua");
        usuario.setNombre("Juan");

        when(managerUserSession.comprobarUsuarioLogeado()).thenReturn(ID_USUARIO);
        when(managerUserSession.usuarioLogeado()).thenReturn(ID_USUARIO);
        when(usuarioService.findById(ID_USUARIO)).thenReturn(usuario);
    }

    private EtiquetaData etiqueta(Long id, String nombre, String color, Long usuarioId) {
        EtiquetaData etiqueta = new EtiquetaData();
        etiqueta.setId(id);
        etiqueta.setNombre(nombre);
        etiqueta.setColor(color);
        etiqueta.setUsuarioId(usuarioId);
        return etiqueta;
    }

    @Test
    public void listadoEtiquetasSinUsuarioLogeadoRedirigeALogin() throws Exception {
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado();

        this.mockMvc.perform(get("/etiquetas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    public void listadoEtiquetasMuestraLasEtiquetasDelUsuario() throws Exception {
        when(etiquetaService.allEtiquetasUsuario(ID_USUARIO)).thenReturn(Arrays.asList(
                etiqueta(10L, "Casa", "#00ff00", ID_USUARIO),
                etiqueta(11L, "Universidad", "#ff0000", ID_USUARIO)));

        this.mockMvc.perform(get("/etiquetas"))
                .andExpect(status().isOk())
                .andExpect(view().name("listaEtiquetas"))
                .andExpect(content().string(containsString("Mis etiquetas")))
                .andExpect(content().string(containsString("Casa")))
                .andExpect(content().string(containsString("Universidad")))
                .andExpect(content().string(containsString("background-color:#ff0000")))
                .andExpect(content().string(containsString("/etiquetas/11/editar")))
                .andExpect(content().string(containsString("/etiquetas/11/borrar")));
    }

    @Test
    public void listadoSinEtiquetasMuestraMensaje() throws Exception {
        when(etiquetaService.allEtiquetasUsuario(ID_USUARIO)).thenReturn(Collections.emptyList());

        this.mockMvc.perform(get("/etiquetas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Todavía no tienes etiquetas")));
    }

    @Test
    public void menuContieneEnlaceAMisEtiquetas() throws Exception {
        when(etiquetaService.allEtiquetasUsuario(ID_USUARIO)).thenReturn(Collections.emptyList());

        this.mockMvc.perform(get("/etiquetas"))
                .andExpect(content().string(containsString("href=\"/etiquetas\"")));
    }

    @Test
    public void crearEtiquetaLlamaAlServicioYRedirigeConMensaje() throws Exception {
        this.mockMvc.perform(post("/etiquetas/nueva")
                        .param("nombre", "Universidad")
                        .param("color", "#ff0000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etiquetas"))
                .andExpect(flash().attribute("mensaje", "Etiqueta creada correctamente"));

        verify(etiquetaService).nuevaEtiquetaUsuario(ID_USUARIO, "Universidad", "#ff0000");
    }

    @Test
    public void crearEtiquetaConErrorMuestraElMensajeDeError() throws Exception {
        when(etiquetaService.nuevaEtiquetaUsuario(ID_USUARIO, "Universidad", "#ff0000"))
                .thenThrow(new EtiquetaServiceException("Ya tienes una etiqueta llamada Universidad"));

        this.mockMvc.perform(post("/etiquetas/nueva")
                        .param("nombre", "Universidad")
                        .param("color", "#ff0000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etiquetas"))
                .andExpect(flash().attribute("error", "Ya tienes una etiqueta llamada Universidad"));
    }

    @Test
    public void editarEtiquetaPropiaLlamaAlServicio() throws Exception {
        when(etiquetaService.findById(11L)).thenReturn(etiqueta(11L, "Universidad", "#ff0000", ID_USUARIO));

        this.mockMvc.perform(post("/etiquetas/11/editar")
                        .param("nombre", "Clases")
                        .param("color", "#00ff00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etiquetas"))
                .andExpect(flash().attribute("mensaje", "Etiqueta modificada correctamente"));

        verify(etiquetaService).modificaEtiqueta(11L, "Clases", "#00ff00");
    }

    @Test
    public void editarEtiquetaDeOtroUsuarioRedirigeALoginYNoLaModifica() throws Exception {
        Long otroUsuario = 2L;
        when(etiquetaService.findById(20L)).thenReturn(etiqueta(20L, "Trabajo", "#0000ff", otroUsuario));
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado(otroUsuario);

        this.mockMvc.perform(post("/etiquetas/20/editar")
                        .param("nombre", "Hackeada")
                        .param("color", "#000000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verify(etiquetaService, never()).modificaEtiqueta(20L, "Hackeada", "#000000");
    }

    @Test
    public void borrarEtiquetaPropiaLlamaAlServicio() throws Exception {
        when(etiquetaService.findById(11L)).thenReturn(etiqueta(11L, "Universidad", "#ff0000", ID_USUARIO));

        this.mockMvc.perform(post("/etiquetas/11/borrar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etiquetas"))
                .andExpect(flash().attribute("mensaje", "Etiqueta borrada correctamente"));

        verify(etiquetaService).borraEtiqueta(11L);
    }

    @Test
    public void borrarEtiquetaDeOtroUsuarioRedirigeALoginYNoLaBorra() throws Exception {
        Long otroUsuario = 2L;
        when(etiquetaService.findById(20L)).thenReturn(etiqueta(20L, "Trabajo", "#0000ff", otroUsuario));
        doThrow(new UsuarioNoLogeadoException()).when(managerUserSession).comprobarUsuarioLogeado(otroUsuario);

        this.mockMvc.perform(post("/etiquetas/20/borrar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verify(etiquetaService, never()).borraEtiqueta(20L);
    }

    @Test
    public void borrarEtiquetaInexistenteDevuelveNotFound() throws Exception {
        when(etiquetaService.findById(99L)).thenReturn(null);

        this.mockMvc.perform(post("/etiquetas/99/borrar"))
                .andExpect(status().isNotFound());

        verify(etiquetaService, never()).borraEtiqueta(99L);
    }

    @Test
    public void borrarEtiquetaConErrorDelServicioMuestraElMensajeDeError() throws Exception {
        when(etiquetaService.findById(11L)).thenReturn(etiqueta(11L, "Universidad", "#ff0000", ID_USUARIO));
        doThrow(new EtiquetaServiceException("No existe etiqueta con id 11"))
                .when(etiquetaService).borraEtiqueta(11L);

        this.mockMvc.perform(post("/etiquetas/11/borrar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/etiquetas"))
                .andExpect(flash().attribute("error", "No existe etiqueta con id 11"));
    }
}
