package madstodolist.repository;

import madstodolist.model.Equipo;
import madstodolist.model.TareaEquipo;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaEquipoTest {

    @Autowired
    private TareaEquipoRepository tareaEquipoRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @Transactional
    public void grabarYBuscarTareaEquipo() {
        // GIVEN
        // Un usuario y un equipo en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Equipo equipo = new Equipo("Proyecto 1");
        equipoRepository.save(equipo);

        // WHEN
        // Guardamos una tarea del equipo creada por el usuario
        TareaEquipo tarea = new TareaEquipo(equipo, usuario, "Preparar la base de datos");
        tareaEquipoRepository.save(tarea);

        // THEN
        // Se le asigna un id y se recupera con sus datos, sin completar
        assertThat(tarea.getId()).isNotNull();
        TareaEquipo tareaBD = tareaEquipoRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.getTitulo()).isEqualTo("Preparar la base de datos");
        assertThat(tareaBD.getEquipo()).isEqualTo(equipo);
        assertThat(tareaBD.getCreador()).isEqualTo(usuario);
        assertThat(tareaBD.isCompletada()).isFalse();
    }
}
