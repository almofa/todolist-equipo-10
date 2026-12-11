package madstodolist.repository;


import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaTest {

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    TareaRepository tareaRepository;

    //
    // Tests modelo Tarea en memoria, sin la conexión con la BD
    //

    @Test
    public void crearTarea() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una nueva tarea con ese usuario,

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // THEN
        // el título y el usuario de la tarea son los correctos.

        assertThat(tarea.getTitulo()).isEqualTo("Práctica 1 de MADS");
        assertThat(tarea.getUsuario()).isEqualTo(usuario);
    }

    @Test
    public void laListaDeTareasDeUnUsuarioSeActualizaEnMemoriaConUnaNuevaTarea() {
        // GIVEN
        // Un usuario nuevo creado en memoria, sin conexión con la BD,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");

        // WHEN
        // se crea una tarea de ese usuario,

        Set<Tarea> tareas = usuario.getTareas();
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // THEN
        // la tarea creada se ha añadido a la lista de tareas del usuario.

        assertThat(usuario.getTareas()).contains(tarea);
        assertThat(tareas).contains(tarea);
    }

    @Test
    public void comprobarIgualdadTareasSinId() {
        // GIVEN
        // Creadas tres tareas sin identificador, y dos de ellas con
        // la misma descripción

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea3 = new Tarea(usuario, "Pagar el alquiler");

        // THEN
        // son iguales (Equal) las tareas que tienen la misma descripción.

        assertThat(tarea1).isEqualTo(tarea2);
        assertThat(tarea1).isNotEqualTo(tarea3);
    }

    @Test
    public void comprobarIgualdadTareasConId() {
        // GIVEN
        // Creadas tres tareas con distintas descripciones y dos de ellas
        // con el mismo identificador,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Lavar la ropa");
        Tarea tarea3 = new Tarea(usuario, "Pagar el alquiler");
        tarea1.setId(1L);
        tarea2.setId(2L);
        tarea3.setId(1L);

        // THEN
        // son iguales (Equal) las tareas que tienen el mismo identificador.

        assertThat(tarea1).isEqualTo(tarea3);
        assertThat(tarea1).isNotEqualTo(tarea2);
    }

    //
    // Tests TareaRepository.
    // El código que trabaja con repositorios debe
    // estar en un entorno transactional, para que todas las peticiones
    // estén en la misma conexión a la base de datos, las entidades estén
    // conectadas y sea posible acceder a colecciones LAZY.
    //

    @Test
    @Transactional
    public void guardarTareaEnBaseDatos() {
        // GIVEN
        // Un usuario en la base de datos.

        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // WHEN
        // salvamos la tarea en la BD,

        tareaRepository.save(tarea);

        // THEN
        // se actualiza el id de la tarea,

        assertThat(tarea.getId()).isNotNull();

        // y con ese identificador se recupera de la base de datos la tarea
        // con los valores correctos de las propiedades y la relación con
        // el usuario actualizado también correctamente (la relación entre tarea
        // y usuario es EAGER).

        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaBD.getTitulo()).isEqualTo(tarea.getTitulo());
        assertThat(tareaBD.getUsuario()).isEqualTo(usuario);
    }

    @Test
    @Transactional
    public void salvarTareaEnBaseDatosConUsuarioNoBDLanzaExcepcion() {
        // GIVEN
        // Un usuario nuevo que no está en la BD
        // y una tarea asociada a ese usuario,

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");

        // WHEN // THEN
        // se lanza una excepción al intentar salvar la tarea en la BD

        Assertions.assertThrows(Exception.class, () -> {
            tareaRepository.save(tarea);
        });
    }

    @Test
    @Transactional
    public void unUsuarioTieneUnaListaDeTareas() {
        // GIVEN
        // Un usuario con 2 tareas en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Long usuarioId = usuario.getId();

        Tarea tarea1 = new Tarea(usuario, "Práctica 1 de MADS");
        Tarea tarea2 = new Tarea(usuario, "Renovar el DNI");
        tareaRepository.save(tarea1);
        tareaRepository.save(tarea2);

        // WHEN
        // recuperamos el ususario de la base de datos,

        Usuario usuarioRecuperado = usuarioRepository.findById(usuarioId).orElse(null);

        // THEN
        // su lista de tareas también se recupera, porque se ha
        // definido la relación de usuario y tareas como EAGER.

        assertThat(usuarioRecuperado.getTareas()).hasSize(2);
    }

    @Test
    @Transactional
    public void añadirUnaTareaAUnUsuarioEnBD() {
        // GIVEN
        // Un usuario en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Long usuarioId = usuario.getId();

        // WHEN
        // Creamos una nueva tarea con el usuario recuperado de la BD
        // y la salvamos,

        Usuario usuarioBD = usuarioRepository.findById(usuarioId).orElse(null);
        Tarea tarea = new Tarea(usuarioBD, "Práctica 1 de MADS");
        tareaRepository.save(tarea);
        Long tareaId = tarea.getId();

        // THEN
        // la tarea queda guardada en la BD asociada al usuario

        Tarea tareaBD = tareaRepository.findById(tareaId).orElse(null);
        assertThat(tareaBD).isEqualTo(tarea);
        assertThat(tarea.getUsuario()).isEqualTo(usuarioBD);

        // y si recuperamos el usuario se obtiene la nueva tarea
        usuarioBD = usuarioRepository.findById(usuarioId).orElse(null);
        assertThat(usuarioBD.getTareas()).contains(tareaBD);
    }


    @Test
    @Transactional
    public void cambioEnLaEntidadEnTransactionalModificaLaBD() {
        // GIVEN
        // Un usuario y una tarea en la base de datos
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 1 de MADS");
        tareaRepository.save(tarea);

        // Recuperamos la tarea
        Long tareaId = tarea.getId();
        tarea = tareaRepository.findById(tareaId).orElse(null);

        // WHEN
        // modificamos la descripción de la tarea

        tarea.setTitulo("Esto es una prueba");

        // THEN
        // la descripción queda actualizada en la BD.

        Tarea tareaBD = tareaRepository.findById(tareaId).orElse(null);
        assertThat(tareaBD.getTitulo()).isEqualTo(tarea.getTitulo());
    }

    @Test
    @Transactional
    public void tareaNuevaTieneCompletadaFalseYSePuedeModificar() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 2 de MADS");

        // WHEN
        tareaRepository.save(tarea);
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        // THEN
        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.isCompletada()).isFalse();

        // WHEN
        tareaBD.setCompletada(true);
        tareaRepository.save(tareaBD);

        // THEN
        Tarea tareaActualizada = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaActualizada.isCompletada()).isTrue();
    }

    @Test
    @Transactional
    public void buscarTareasPorUsuarioYEstadoCompletada() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tarea1 = new Tarea(usuario, "Tarea pendiente 1");
        Tarea tarea2 = new Tarea(usuario, "Tarea completada");
        tarea2.setCompletada(true);
        Tarea tarea3 = new Tarea(usuario, "Tarea pendiente 2");

        tareaRepository.save(tarea1);
        tareaRepository.save(tarea2);
        tareaRepository.save(tarea3);

        // WHEN
        java.util.List<Tarea> pendientes = tareaRepository.findByUsuarioIdAndCompletadaOrderByIdAsc(usuario.getId(), false);
        java.util.List<Tarea> completadas = tareaRepository.findByUsuarioIdAndCompletadaOrderByIdAsc(usuario.getId(), true);

        // THEN
        assertThat(pendientes).hasSize(2);
        assertThat(pendientes).extracting(Tarea::getTitulo).containsExactly("Tarea pendiente 1", "Tarea pendiente 2");

        assertThat(completadas).hasSize(1);
        assertThat(completadas.get(0).getTitulo()).isEqualTo("Tarea completada");
    }

    @Test
    @Transactional
    public void tareaNuevaTienePrioridadMediaPorDefectoYSePuedeModificar() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica 5 de MADS");

        // WHEN
        tareaRepository.save(tarea);
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        // THEN
        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.getPrioridad()).isEqualTo("MEDIA");

        // WHEN
        tareaBD.setPrioridad("ALTA");
        tareaRepository.save(tareaBD);

        // THEN
        Tarea tareaActualizada = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaActualizada.getPrioridad()).isEqualTo("ALTA");
    }

    @Test
    @Transactional
    public void buscarTareasPorUsuarioYPrioridad() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tareaAlta = new Tarea(usuario, "Tarea urgente");
        tareaAlta.setPrioridad("ALTA");

        Tarea tareaMedia = new Tarea(usuario, "Tarea normal");
        // Por defecto es MEDIA

        Tarea tareaAltaCompletada = new Tarea(usuario, "Tarea urgente hecha");
        tareaAltaCompletada.setPrioridad("ALTA");
        tareaAltaCompletada.setCompletada(true);

        tareaRepository.save(tareaAlta);
        tareaRepository.save(tareaMedia);
        tareaRepository.save(tareaAltaCompletada);

        // WHEN
        java.util.List<Tarea> altas = tareaRepository.findByUsuarioIdAndPrioridadOrderByIdAsc(usuario.getId(), "ALTA");
        java.util.List<Tarea> altasPendientes = tareaRepository.findByUsuarioIdAndCompletadaAndPrioridadOrderByIdAsc(usuario.getId(), false, "ALTA");

        // THEN
        assertThat(altas).hasSize(2);
        assertThat(altas).extracting(Tarea::getTitulo).containsExactly("Tarea urgente", "Tarea urgente hecha");

        assertThat(altasPendientes).hasSize(1);
        assertThat(altasPendientes.get(0).getTitulo()).isEqualTo("Tarea urgente");
    }

    @Test
    @Transactional
    public void tareaNuevaTieneDificultadMediaPorDefectoYSePuedeModificar() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);
        Tarea tarea = new Tarea(usuario, "Práctica dificultad");

        // WHEN
        tareaRepository.save(tarea);
        Tarea tareaBD = tareaRepository.findById(tarea.getId()).orElse(null);

        // THEN
        assertThat(tareaBD).isNotNull();
        assertThat(tareaBD.getDificultad()).isEqualTo("MEDIA");

        // WHEN
        tareaBD.setDificultad("DIFICIL");
        tareaRepository.save(tareaBD);

        // THEN
        Tarea tareaActualizada = tareaRepository.findById(tarea.getId()).orElse(null);
        assertThat(tareaActualizada.getDificultad()).isEqualTo("DIFICIL");
    }

    @Test
    @Transactional
    public void buscarTareasPorUsuarioYDificultad() {
        // GIVEN
        Usuario usuario = new Usuario("user@ua");
        usuarioRepository.save(usuario);

        Tarea tareaDificil = new Tarea(usuario, "Tarea compleja");
        tareaDificil.setDificultad("DIFICIL");

        Tarea tareaMedia = new Tarea(usuario, "Tarea estandar");
        // Por defecto es MEDIA

        Tarea tareaDificilCompletada = new Tarea(usuario, "Tarea compleja hecha");
        tareaDificilCompletada.setDificultad("DIFICIL");
        tareaDificilCompletada.setCompletada(true);

        tareaRepository.save(tareaDificil);
        tareaRepository.save(tareaMedia);
        tareaRepository.save(tareaDificilCompletada);

        // WHEN
        java.util.List<Tarea> dificiles = tareaRepository.findByUsuarioIdAndDificultadOrderByIdAsc(usuario.getId(), "DIFICIL");
        java.util.List<Tarea> dificilesPendientes = tareaRepository.findByUsuarioIdAndCompletadaAndDificultadOrderByIdAsc(usuario.getId(), false, "DIFICIL");

        // THEN
        assertThat(dificiles).hasSize(2);
        assertThat(dificiles).extracting(Tarea::getTitulo).containsExactly("Tarea compleja", "Tarea compleja hecha");

        assertThat(dificilesPendientes).hasSize(1);
        assertThat(dificilesPendientes.get(0).getTitulo()).isEqualTo("Tarea compleja");
    }

    @Test
    public void unaTareaEstaVencidaSiSuFechaFinYaHaPasadoYNoEstaCompletada() {
        // GIVEN
        // Un usuario con varias tareas creadas en memoria y una fecha de referencia "hoy",

        Usuario usuario = new Usuario("juan.gutierrez@gmail.com");
        LocalDate hoy = LocalDate.of(2026, 12, 9);

        Tarea atrasada = new Tarea(usuario, "Entregar práctica 4");
        atrasada.setFechaFin(hoy.minusDays(1));

        Tarea atrasadaPeroCompletada = new Tarea(usuario, "Entregar práctica 3");
        atrasadaPeroCompletada.setFechaFin(hoy.minusDays(10));
        atrasadaPeroCompletada.setCompletada(true);

        Tarea venceHoy = new Tarea(usuario, "Entregar práctica 5");
        venceHoy.setFechaFin(hoy);

        Tarea futura = new Tarea(usuario, "Entregar práctica 6");
        futura.setFechaFin(hoy.plusDays(7));

        Tarea sinFechaFin = new Tarea(usuario, "Leer apuntes");

        // WHEN, THEN
        // solo está vencida la tarea cuya fecha de fin es anterior a hoy y no está completada.

        assertThat(atrasada.isVencida(hoy)).isTrue();
        assertThat(atrasadaPeroCompletada.isVencida(hoy)).isFalse();
        assertThat(venceHoy.isVencida(hoy)).isFalse();
        assertThat(futura.isVencida(hoy)).isFalse();
        assertThat(sinFechaFin.isVencida(hoy)).isFalse();
    }

    @Test
    @Transactional
    public void tareaNuevaTieneEliminadaFalseYConsultasPapeleraFiltranCorrectamente() {
        // GIVEN
        Usuario usuario = new Usuario("papelera.repo@ua");
        usuarioRepository.save(usuario);

        Tarea activa = new Tarea(usuario, "Tarea activa");
        Tarea descartada = new Tarea(usuario, "Tarea descartada");
        descartada.setEliminada(true);
        descartada.setFechaEliminacion(java.time.LocalDateTime.now());

        tareaRepository.save(activa);
        tareaRepository.save(descartada);

        // WHEN
        java.util.List<Tarea> activas = tareaRepository.findByUsuarioIdAndEliminadaFalseOrderByIdAsc(usuario.getId());
        java.util.List<Tarea> papelera = tareaRepository.findByUsuarioIdAndEliminadaTrueOrderByFechaEliminacionDesc(usuario.getId());

        // THEN
        assertThat(activa.isEliminada()).isFalse();
        assertThat(activa.getFechaEliminacion()).isNull();
        assertThat(activas).extracting(Tarea::getTitulo).containsExactly("Tarea activa");
        assertThat(papelera).extracting(Tarea::getTitulo).containsExactly("Tarea descartada");
    }
}
