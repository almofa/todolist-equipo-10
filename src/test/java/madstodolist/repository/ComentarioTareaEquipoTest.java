package madstodolist.repository;

import madstodolist.model.ComentarioTareaEquipo;
import madstodolist.model.Equipo;
import madstodolist.model.TareaEquipo;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class ComentarioTareaEquipoTest {

    @Autowired
    private ComentarioTareaEquipoRepository comentarioRepository;

    @Autowired
    private TareaEquipoRepository tareaEquipoRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @Transactional
    public void grabarYRecuperarLosComentariosDeUnaTareaEnOrdenDeFecha() {
        // GIVEN
        // Una tarea de equipo y otra tarea distinta
        Usuario usuario = usuarioRepository.save(new Usuario("user@ua"));
        Equipo equipo = equipoRepository.save(new Equipo("Proyecto 1"));
        TareaEquipo tarea = tareaEquipoRepository.save(new TareaEquipo(equipo, usuario, "Diseñar el login"));
        TareaEquipo otra = tareaEquipoRepository.save(new TareaEquipo(equipo, usuario, "Otra tarea"));
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 13, 10, 0);

        // WHEN
        // Se guardan dos comentarios en la tarea (el segundo con fecha anterior) y uno en la otra
        comentarioRepository.save(new ComentarioTareaEquipo(tarea, usuario, "Segundo", ahora.plusMinutes(5)));
        comentarioRepository.save(new ComentarioTareaEquipo(tarea, usuario, "Primero", ahora));
        comentarioRepository.save(new ComentarioTareaEquipo(otra, usuario, "De otra tarea", ahora));

        // THEN
        // Se recuperan solo los de la tarea, del más antiguo al más reciente
        List<ComentarioTareaEquipo> comentarios = comentarioRepository.findByTareaIdOrderByFechaAscIdAsc(tarea.getId());
        assertThat(comentarios).extracting(ComentarioTareaEquipo::getTexto).containsExactly("Primero", "Segundo");
        assertThat(comentarios.get(0).getAutor()).isEqualTo(usuario);
        assertThat(comentarios.get(0).getFecha()).isEqualTo(ahora);
    }
}
