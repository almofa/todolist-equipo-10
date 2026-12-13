package madstodolist.service;

import madstodolist.dto.ComentarioTareaEquipoData;
import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.repository.ComentarioTareaEquipoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Tests de la historia 010: comentarios en las tareas de equipo
@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioTareaEquipoServiceTest {

    @Autowired
    TareaEquipoService tareaEquipoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    UsuarioService usuarioService;

    private Long nicoleId;
    private Long anaId;
    private Long equipoId;
    private Long tareaId;

    Long addUsuario(String email, String nombre) {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    // Equipo con Nicole y Ana como miembros y una tarea
    void crearEquipoConTarea() {
        nicoleId = addUsuario("nicole@ua", "Nicole");
        anaId = addUsuario("ana@ua", "Ana");
        equipoId = equipoService.crearEquipo("Proyecto 1").getId();
        equipoService.añadirUsuarioAEquipo(equipoId, nicoleId);
        equipoService.añadirUsuarioAEquipo(equipoId, anaId);
        tareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Preparar la base de datos").getId();
    }

    @Test
    public void miembrosComentanUnaTareaYVenLaConversacionEnOrden() {
        crearEquipoConTarea();
        LocalDateTime antes = LocalDateTime.now().minusSeconds(1);

        // WHEN: Ana comenta y después Nicole
        ComentarioTareaEquipoData comentario = tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "He creado las tablas");
        tareaEquipoService.comentarTareaEquipo(tareaId, nicoleId, "Perfecto, gracias");

        // THEN: el comentario tiene autor y fecha
        assertThat(comentario.getId()).isNotNull();
        assertThat(comentario.getAutorNombre()).isEqualTo("Ana");
        assertThat(comentario.getFecha()).isAfter(antes);

        // y los dos miembros ven la conversación del más antiguo al más reciente
        List<ComentarioTareaEquipoData> comentarios = tareaEquipoService.comentariosTareaEquipo(tareaId, nicoleId);
        assertThat(comentarios).extracting(ComentarioTareaEquipoData::getTexto)
                .containsExactly("He creado las tablas", "Perfecto, gracias");
        assertThat(comentarios).extracting(ComentarioTareaEquipoData::getAutorNombre)
                .containsExactly("Ana", "Nicole");
    }

    @Test
    public void noSePuedeComentarConUnTextoVacioODemasiadoLargo() {
        crearEquipoConTarea();
        String texto500 = new String(new char[500]).replace('\0', 'a');

        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "   "))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("vacío");
        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(tareaId, anaId, null))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("vacío");
        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(tareaId, anaId, texto500 + "a"))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("500");

        // 500 caracteres sí se aceptan, y solo se ha guardado ese
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, texto500);
        assertThat(tareaEquipoService.comentariosTareaEquipo(tareaId, anaId)).hasSize(1);
    }

    @Test
    public void unUsuarioQueNoEsMiembroNoPuedeComentarNiVerLosComentarios() {
        crearEquipoConTarea();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Comentario interno");

        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(tareaId, ajenoId, "Intruso"))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");
        assertThatThrownBy(() -> tareaEquipoService.comentariosTareaEquipo(tareaId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");

        // Una tarea que no existe
        assertThatThrownBy(() -> tareaEquipoService.comentarTareaEquipo(999L, anaId, "Hola"))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("No existe la tarea");

        // Solo está el comentario de Ana
        assertThat(tareaEquipoService.comentariosTareaEquipo(tareaId, anaId)).hasSize(1);
    }

    @Autowired
    ComentarioTareaEquipoRepository comentarioRepository;

    @Test
    public void alBorrarLaTareaOElEquipoSeBorranSusComentarios() {
        crearEquipoConTarea();
        Long otraTareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Otra tarea").getId();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Uno");
        tareaEquipoService.comentarTareaEquipo(tareaId, nicoleId, "Dos");
        tareaEquipoService.comentarTareaEquipo(otraTareaId, anaId, "Tres");

        // WHEN: se borra la primera tarea
        tareaEquipoService.borrarTareaEquipo(tareaId, nicoleId);

        // THEN: solo queda el comentario de la otra tarea
        assertThat(comentarioRepository.count()).isEqualTo(1);

        // WHEN: se borra el equipo
        equipoService.borrarEquipo(equipoId);

        // THEN: no queda ningún comentario
        assertThat(comentarioRepository.count()).isZero();
    }

    @Test
    public void laListaDeTareasDelEquipoIndicaCuantosComentariosTieneCadaTarea() {
        crearEquipoConTarea();
        Long otraTareaId = tareaEquipoService.crearTareaEquipo(equipoId, nicoleId, "Otra tarea").getId();
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Uno");
        tareaEquipoService.comentarTareaEquipo(tareaId, nicoleId, "Dos");

        List<TareaEquipoData> tareas = tareaEquipoService.tareasEquipo(equipoId, anaId);

        assertThat(tareas).extracting(TareaEquipoData::getId).containsExactly(tareaId, otraTareaId);
        assertThat(tareas).extracting(TareaEquipoData::getNumComentarios).containsExactly(2, 0);
    }

    @Test
    public void obtenerElDetalleDeUnaTareaSoloSiEresMiembro() {
        crearEquipoConTarea();
        Long ajenoId = addUsuario("ajeno@ua", "Ajeno");
        tareaEquipoService.comentarTareaEquipo(tareaId, anaId, "Uno");

        TareaEquipoData tarea = tareaEquipoService.tareaEquipo(tareaId, anaId);
        assertThat(tarea.getTitulo()).isEqualTo("Preparar la base de datos");
        assertThat(tarea.getEquipoId()).isEqualTo(equipoId);
        assertThat(tarea.getEquipoNombre()).isEqualTo("Proyecto 1");
        assertThat(tarea.getNumComentarios()).isEqualTo(1);

        assertThatThrownBy(() -> tareaEquipoService.tareaEquipo(tareaId, ajenoId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("no pertenece al equipo");
        assertThatThrownBy(() -> tareaEquipoService.tareaEquipo(999L, anaId))
                .isInstanceOf(TareaEquipoServiceException.class)
                .hasMessageContaining("No existe la tarea");
    }
}
