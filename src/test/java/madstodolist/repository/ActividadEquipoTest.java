package madstodolist.repository;

import madstodolist.model.ActividadEquipo;
import madstodolist.model.Equipo;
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
public class ActividadEquipoTest {

    @Autowired
    private ActividadEquipoRepository actividadRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @Transactional
    public void recuperarLasVeinteUltimasActividadesDeUnEquipoDeLaMasRecienteALaMasAntigua() {
        // GIVEN: 25 actividades en un equipo y una en otro
        Usuario usuario = usuarioRepository.save(new Usuario("user@ua"));
        Equipo equipo = equipoRepository.save(new Equipo("Proyecto 1"));
        Equipo otro = equipoRepository.save(new Equipo("Proyecto 2"));
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 13, 10, 0);
        for (int i = 1; i <= 25; i++)
            actividadRepository.save(new ActividadEquipo(equipo, usuario, "acción " + i, inicio.plusMinutes(i)));
        actividadRepository.save(new ActividadEquipo(otro, usuario, "de otro equipo", inicio.plusHours(5)));

        // WHEN
        List<ActividadEquipo> actividad = actividadRepository.findTop20ByEquipoIdOrderByFechaDescIdDesc(equipo.getId());

        // THEN: solo las del equipo, las 20 más recientes, de la 25 a la 6
        assertThat(actividad).hasSize(20);
        assertThat(actividad.get(0).getDescripcion()).isEqualTo("acción 25");
        assertThat(actividad.get(19).getDescripcion()).isEqualTo("acción 6");
        assertThat(actividad.get(0).getAutor()).isEqualTo(usuario);
        assertThat(actividad.get(0).getFecha()).isEqualTo(inicio.plusMinutes(25));
    }
}
