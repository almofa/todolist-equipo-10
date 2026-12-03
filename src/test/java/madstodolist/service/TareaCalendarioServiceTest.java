package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
@Transactional
public class TareaCalendarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private TareaService tareaService;

    @Test
    public void alCrearTareaSeAsignaFechaInicioActual() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("calendario@ua.es");
        usuario.setNombre("Usuario Calendario");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Preparar entrega", "MEDIA");

        assertThat(tarea.getFechaInicio()).isEqualTo(LocalDate.now());
        assertThat(tarea.getFechaFin()).isNull();
        assertThat(tarea.getColorCalendario()).contains("background-color:");
    }

    @Test
    public void actualizarFechaFinValidaYGuardaCorrectamente() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("fechas@ua.es");
        usuario.setNombre("Usuario Fechas");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Revisar PR", "ALTA");
        LocalDate fechaFinValida = LocalDate.now().plusDays(5);

        TareaData actualizada = tareaService.actualizarFechaFinTarea(tarea.getId(), fechaFinValida);

        assertThat(actualizada.getFechaInicio()).isEqualTo(LocalDate.now());
        assertThat(actualizada.getFechaFin()).isEqualTo(fechaFinValida);
    }

    @Test
    public void actualizarFechaFinAnteriorAInicioLanzaExcepcion() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("errorfecha@ua.es");
        usuario.setNombre("Usuario Error Fecha");
        usuario.setPassword("1234");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea con fecha inválida", "BAJA");
        LocalDate fechaAnterior = LocalDate.now().minusDays(1);

        assertThatThrownBy(() -> tareaService.actualizarFechaFinTarea(tarea.getId(), fechaAnterior))
                .isInstanceOf(TareaServiceException.class);
    }
}