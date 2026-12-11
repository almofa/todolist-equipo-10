package madstodolist.service;

import madstodolist.dto.EstadisticasTareaData;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Tarea;
import madstodolist.repository.TareaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class TareaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    EtiquetaService etiquetaService;

    @Autowired
    TareaRepository tareaRepository;

    @Autowired
    GeneradorTareasIAService generadorTareasIAService;

    @Autowired
    RestTemplate iaRestTemplate;

    Map<String, Long> addUsuarioTareasBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");

        UsuarioData usuarioNuevo = usuarioService.registrar(usuario);

        TareaData tarea1 = tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Lavar coche");
        tareaService.nuevaTareaUsuario(usuarioNuevo.getId(), "Renovar DNI");

        Map<String, Long> ids = new HashMap<>();
        ids.put("usuarioId", usuarioNuevo.getId());
        ids.put("tareaId", tarea1.getId());
        return ids;
    }

    @Test
    public void testNuevaTareaUsuario() {
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");

        TareaData nuevaTarea = tareaService.nuevaTareaUsuario(usuarioId, "Práctica 1 de MADS");

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);

        assertThat(tareas).hasSize(3);
        assertThat(tareas).contains(nuevaTarea);
    }

    @Test
    public void testBuscarTarea() {
        Long tareaId = addUsuarioTareasBD().get("tareaId");

        TareaData lavarCoche = tareaService.findById(tareaId);

        assertThat(lavarCoche).isNotNull();
        assertThat(lavarCoche.getTitulo()).isEqualTo("Lavar coche");
    }

    @Test
    public void testModificarTarea() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        tareaService.modificaTarea(tareaId, "Limpiar los cristales del coche");

        TareaData tareaBD = tareaService.findById(tareaId);
        assertThat(tareaBD.getTitulo()).isEqualTo("Limpiar los cristales del coche");

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);
        assertThat(tareas).contains(tareaBD);
    }

    @Test
    public void testBorrarTarea() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        tareaService.borraTarea(tareaId);

        assertThat(tareaService.findById(tareaId)).isNull();

        List<TareaData> tareas = tareaService.allTareasUsuario(usuarioId);
        assertThat(tareas).hasSize(1);
    }

    @Test
    public void asignarEtiquetaATarea() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        assertThat(tareaService.usuarioContieneTarea(usuarioId, tareaId)).isTrue();
    }

    @Test
    public void testCambiarEstadoCompletadaTarea() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long tareaId = ids.get("tareaId");

        TareaData tareaInicial = tareaService.findById(tareaId);
        assertThat(tareaInicial.isCompletada()).isFalse();

        TareaData tareaCompletada = tareaService.cambiarEstadoCompletada(tareaId);
        assertThat(tareaCompletada.isCompletada()).isTrue();
        assertThat(tareaService.findById(tareaId).isCompletada()).isTrue();

        TareaData tareaPendiente = tareaService.cambiarEstadoCompletada(tareaId);
        assertThat(tareaPendiente.isCompletada()).isFalse();
        assertThat(tareaService.findById(tareaId).isCompletada()).isFalse();
    }

    @Test
    public void testCambiarEstadoTareaInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> tareaService.cambiarEstadoCompletada(999L))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testFiltrarTareasUsuarioPorEstado() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tareaId");

        tareaService.cambiarEstadoCompletada(tarea1Id);

        List<TareaData> todas = tareaService.allTareasUsuarioPorEstado(usuarioId, "todas");
        List<TareaData> pendientes = tareaService.allTareasUsuarioPorEstado(usuarioId, "pendientes");
        List<TareaData> completadas = tareaService.allTareasUsuarioPorEstado(usuarioId, "completadas");

        assertThat(todas).hasSize(2);
        assertThat(pendientes).hasSize(1);
        assertThat(pendientes.get(0).getTitulo()).isEqualTo("Renovar DNI");
        assertThat(completadas).hasSize(1);
        assertThat(completadas.get(0).getTitulo()).isEqualTo("Lavar coche");
    }

    @Test
    public void testContarTareasUsuarioPorEstado() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        tareaService.cambiarEstadoCompletada(ids.get("tareaId"));

        long pendientes = tareaService.contarTareasPorEstado(usuarioId, false);
        long completadas = tareaService.contarTareasPorEstado(usuarioId, true);

        assertThat(pendientes).isEqualTo(1);
        assertThat(completadas).isEqualTo(1);
    }

    @Test
    public void testCrearYModificarTareaConPrioridad() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaPorDefectoId = ids.get("tareaId");

        TareaData tareaPorDefecto = tareaService.findById(tareaPorDefectoId);
        assertThat(tareaPorDefecto.getPrioridad()).isEqualTo("MEDIA");

        TareaData tareaAlta = tareaService.nuevaTareaUsuario(usuarioId, "Entregar memoria", "ALTA");
        assertThat(tareaAlta.getPrioridad()).isEqualTo("ALTA");
        assertThat(tareaService.findById(tareaAlta.getId()).getPrioridad()).isEqualTo("ALTA");

        TareaData tareaModificada = tareaService.modificaTarea(tareaAlta.getId(), "Entregar memoria final", "BAJA");
        assertThat(tareaModificada.getTitulo()).isEqualTo("Entregar memoria final");
        assertThat(tareaModificada.getPrioridad()).isEqualTo("BAJA");
        assertThat(tareaService.findById(tareaAlta.getId()).getPrioridad()).isEqualTo("BAJA");
    }

    @Test
    public void testFiltrarTareasPorEstadoYPrioridad() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        TareaData altaPendiente = tareaService.nuevaTareaUsuario(usuarioId, "Examen MADS", "ALTA");
        TareaData altaCompletada = tareaService.nuevaTareaUsuario(usuarioId, "Enviar practica", "ALTA");
        tareaService.cambiarEstadoCompletada(altaCompletada.getId());

        List<TareaData> todasAltas = tareaService.allTareasUsuarioPorEstadoYPrioridad(usuarioId, "todas", "ALTA");
        List<TareaData> pendientesAltas = tareaService.allTareasUsuarioPorEstadoYPrioridad(usuarioId, "pendientes", "ALTA");
        List<TareaData> completadasAltas = tareaService.allTareasUsuarioPorEstadoYPrioridad(usuarioId, "completadas", "ALTA");
        List<TareaData> pendientesTodasPrioridades = tareaService.allTareasUsuarioPorEstadoYPrioridad(usuarioId, "pendientes", "TODAS");

        assertThat(todasAltas).hasSize(2);
        assertThat(todasAltas).extracting(TareaData::getTitulo).containsExactly("Examen MADS", "Enviar practica");

        assertThat(pendientesAltas).hasSize(1);
        assertThat(pendientesAltas.get(0).getTitulo()).isEqualTo("Examen MADS");

        assertThat(completadasAltas).hasSize(1);
        assertThat(completadasAltas.get(0).getTitulo()).isEqualTo("Enviar practica");

        assertThat(pendientesTodasPrioridades).hasSize(3);
    }

    @Test
    public void testModificarTareaConPrioridadInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> tareaService.modificaTarea(999L, "Titulo", "ALTA"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testCrearTareaConPrioridadNoValidaLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        assertThatThrownBy(() -> tareaService.nuevaTareaUsuario(usuarioId, "Tarea rara", "URGENTE"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testModificarTareaConPrioridadNoValidaLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long tareaId = ids.get("tareaId");

        assertThatThrownBy(() -> tareaService.modificaTarea(tareaId, "Nuevo titulo", "CRITICA"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testPrioridadConEspaciosYMinusculasSeNormaliza() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea con espacios", "  alta  ");
        assertThat(tarea.getPrioridad()).isEqualTo("ALTA");

        List<TareaData> filtradas = tareaService.allTareasUsuarioPorEstadoYPrioridad(usuarioId, " todas ", " alta ");
        assertThat(filtradas).hasSize(1);
        assertThat(filtradas.get(0).getId()).isEqualTo(tarea.getId());
    }

    @Test
    public void actualizarProgresoActualizaValorYColor() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("progreso@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea con progreso");
        assertThat(tarea.getProgreso()).isEqualTo(0);
        assertThat(tarea.getColorProgreso()).isEqualTo("secondary");

        TareaData enProgresoBajo = tareaService.actualizarProgreso(tarea.getId(), 25);
        assertThat(enProgresoBajo.getProgreso()).isEqualTo(25);
        assertThat(enProgresoBajo.getColorProgreso()).isEqualTo("warning");
        assertThat(enProgresoBajo.isCompletada()).isFalse();

        TareaData enProgresoMedio = tareaService.actualizarProgreso(tarea.getId(), 60);
        assertThat(enProgresoMedio.getProgreso()).isEqualTo(60);
        assertThat(enProgresoMedio.getColorProgreso()).isEqualTo("info");

        TareaData completada = tareaService.actualizarProgreso(tarea.getId(), 100);
        assertThat(completada.getProgreso()).isEqualTo(100);
        assertThat(completada.getColorProgreso()).isEqualTo("success");
        assertThat(completada.isCompletada()).isTrue();

        TareaData devueltaAEnCurso = tareaService.actualizarProgreso(tarea.getId(), 50);
        assertThat(devueltaAEnCurso.getProgreso()).isEqualTo(50);
        assertThat(devueltaAEnCurso.getColorProgreso()).isEqualTo("info");
        assertThat(devueltaAEnCurso.isCompletada()).isFalse();
    }

    @Test
    public void actualizarProgresoAcotaValoresFueraDeRango() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("rango@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea rango");

        TareaData menorCero = tareaService.actualizarProgreso(tarea.getId(), -15);
        assertThat(menorCero.getProgreso()).isEqualTo(0);

        TareaData mayorCien = tareaService.actualizarProgreso(tarea.getId(), 150);
        assertThat(mayorCien.getProgreso()).isEqualTo(100);
        assertThat(mayorCien.isCompletada()).isTrue();
    }

    @Test
    public void actualizarProgresoTareaInexistenteLanzaExcepcion() {
        assertThatThrownBy(() -> tareaService.actualizarProgreso(9999L, 50))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void cambiarEstadoCompletadaSincronizaProgreso() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("estado.progreso@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea estado");

        TareaData completada = tareaService.cambiarEstadoCompletada(tarea.getId());
        assertThat(completada.isCompletada()).isTrue();
        assertThat(completada.getProgreso()).isEqualTo(100);

        TareaData reabierta = tareaService.cambiarEstadoCompletada(tarea.getId());
        assertThat(reabierta.isCompletada()).isFalse();
        assertThat(reabierta.getProgreso()).isEqualTo(0);
    }

    @Test
    public void crearListarEditarAlternarYBorrarSubtareasRecalculaProgreso() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("subtareas.service@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Preparar entrega");

        SubtareaData sub1 = tareaService.crearSubtarea(tarea.getId(), "Escribir código");
        SubtareaData sub2 = tareaService.crearSubtarea(tarea.getId(), "Pasar tests");

        List<SubtareaData> lista = tareaService.subtareasDeTarea(tarea.getId());
        assertThat(lista).hasSize(2);
        assertThat(tareaService.findById(tarea.getId()).getProgreso()).isEqualTo(0);
        assertThat(tareaService.findById(tarea.getId()).isCompletada()).isFalse();

        SubtareaData sub1Editada = tareaService.modificarSubtarea(sub1.getId(), "Escribir código y javadoc");
        assertThat(sub1Editada.getTitulo()).isEqualTo("Escribir código y javadoc");

        tareaService.alternarSubtarea(sub1.getId());
        TareaData trasUnaCompletada = tareaService.findById(tarea.getId());
        assertThat(trasUnaCompletada.getProgreso()).isEqualTo(50);
        assertThat(trasUnaCompletada.isCompletada()).isFalse();

        tareaService.alternarSubtarea(sub2.getId());
        TareaData trasTodasCompletadas = tareaService.findById(tarea.getId());
        assertThat(trasTodasCompletadas.getProgreso()).isEqualTo(100);
        assertThat(trasTodasCompletadas.isCompletada()).isTrue();

        Long usuarioIdDevuelto = tareaService.borrarSubtarea(sub1.getId());
        assertThat(usuarioIdDevuelto).isEqualTo(usuario.getId());
        assertThat(tareaService.subtareasDeTarea(tarea.getId())).hasSize(1);
        assertThat(tareaService.findById(tarea.getId()).getProgreso()).isEqualTo(100);

        tareaService.borrarSubtarea(sub2.getId());
        assertThat(tareaService.subtareasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void operacionesSubtareaConTituloVacioOIdInexistenteLanzanExcepcion() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("subtareas.error@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.nuevaTareaUsuario(usuario.getId(), "Tarea validación");

        assertThatThrownBy(() -> tareaService.crearSubtarea(tarea.getId(), "   "))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.crearSubtarea(999999L, "Subtarea válida"))
                .isInstanceOf(TareaServiceException.class);

        SubtareaData sub = tareaService.crearSubtarea(tarea.getId(), "Subtarea inicial");

        assertThatThrownBy(() -> tareaService.modificarSubtarea(sub.getId(), ""))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.alternarSubtarea(999999L))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.borrarSubtarea(999999L))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testCrearYModificarTareaConDificultad() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaPorDefectoId = ids.get("tareaId");

        TareaData tareaPorDefecto = tareaService.findById(tareaPorDefectoId);
        assertThat(tareaPorDefecto.getDificultad()).isEqualTo("MEDIA");

        TareaData tareaDificil = tareaService.nuevaTareaUsuario(usuarioId, "Arquitectura limpia", "ALTA", "DIFICIL");
        assertThat(tareaDificil.getPrioridad()).isEqualTo("ALTA");
        assertThat(tareaDificil.getDificultad()).isEqualTo("DIFICIL");
        assertThat(tareaService.findById(tareaDificil.getId()).getDificultad()).isEqualTo("DIFICIL");

        TareaData tareaModificada = tareaService.modificaTarea(tareaDificil.getId(), "Arquitectura v2", "MEDIA", "FACIL");
        assertThat(tareaModificada.getTitulo()).isEqualTo("Arquitectura v2");
        assertThat(tareaModificada.getPrioridad()).isEqualTo("MEDIA");
        assertThat(tareaModificada.getDificultad()).isEqualTo("FACIL");
        assertThat(tareaService.findById(tareaDificil.getId()).getDificultad()).isEqualTo("FACIL");
    }

    @Test
    public void testCrearYModificarTareaConDificultadNoValidaLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId");

        assertThatThrownBy(() -> tareaService.nuevaTareaUsuario(usuarioId, "Tarea rara", "ALTA", "IMPOSIBLE"))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.modificaTarea(tareaId, "Nuevo titulo", "MEDIA", "EXTREMA"))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.modificaTarea(9999L, "Inexistente", "MEDIA", "FACIL"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testDificultadConEspaciosYMinusculasSeNormaliza() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        TareaData tarea = tareaService.nuevaTareaUsuario(usuarioId, "Tarea normalizada", " baja ", "  facil  ");
        assertThat(tarea.getPrioridad()).isEqualTo("BAJA");
        assertThat(tarea.getDificultad()).isEqualTo("FACIL");
    }

    @Test
    public void testFiltrarYOrdenarTareasPorEstadoPrioridadYDificultad() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        tareaService.nuevaTareaUsuario(usuarioId, "Tarea facil baja", "BAJA", "FACIL");
        TareaData tDificilAlta = tareaService.nuevaTareaUsuario(usuarioId, "Tarea dificil alta", "ALTA", "DIFICIL");
        TareaData tDificilCompletada = tareaService.nuevaTareaUsuario(usuarioId, "Tarea dificil hecha", "ALTA", "DIFICIL");
        tareaService.cambiarEstadoCompletada(tDificilCompletada.getId());

        List<TareaData> pendientesAltaDificil = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "pendientes", "ALTA", "DIFICIL", "RECIENTES");
        assertThat(pendientesAltaDificil).hasSize(1);
        assertThat(pendientesAltaDificil.get(0).getId()).isEqualTo(tDificilAlta.getId());

        List<TareaData> ordenDificultad = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "pendientes", "TODAS", "TODAS", "DIFICULTAD");
        assertThat(ordenDificultad).hasSize(4);
        assertThat(ordenDificultad.get(0).getDificultad()).isEqualTo("DIFICIL");
        assertThat(ordenDificultad.get(3).getDificultad()).isEqualTo("FACIL");

        List<TareaData> ordenPrioridad = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "pendientes", "TODAS", "TODAS", "PRIORIDAD");
        assertThat(ordenPrioridad).hasSize(4);
        assertThat(ordenPrioridad.get(0).getPrioridad()).isEqualTo("ALTA");
        assertThat(ordenPrioridad.get(3).getPrioridad()).isEqualTo("BAJA");

        List<TareaData> ordenRecientes = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "pendientes", "TODAS", "TODAS", "RECIENTES");
        assertThat(ordenRecientes.get(0).getId()).isEqualTo(tDificilAlta.getId());
    }

    @Test
    public void testFiltrarConDificultadInvalidaLanzaExcepcion() {
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");

        assertThatThrownBy(() -> tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "IMPOSIBLE", "RECIENTES"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testFiltrarTareasPorEtiqueta() {
        // GIVEN
        // Un usuario con dos tareas y dos etiquetas, una de ellas asignada solo a la primera tarea
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        EtiquetaData sinTareas = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Sin tareas", "#dc3545");
        etiquetaService.asignarEtiquetaATarea(ids.get("tareaId"), casa.getId());

        // WHEN, THEN
        // Con la etiqueta solo se obtiene la tarea que la tiene
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", casa.getId(), "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Lavar coche");

        // Con una etiqueta que no tiene ninguna tarea no se obtiene nada
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", sinTareas.getId(), "RECIENTES")).isEmpty();

        // Sin etiqueta se obtienen todas
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", null, "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Renovar DNI", "Lavar coche");
    }

    @Test
    public void testFiltrarTareasPorEtiquetaYOtrosFiltros() {
        // GIVEN
        // Varias tareas con la misma etiqueta, y otra que cumple los demás filtros pero no tiene la etiqueta
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        EtiquetaData casa = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Casa", "#28a745");
        TareaData buscada = tareaService.nuevaTareaUsuario(usuarioId, "Buscada", "ALTA", "DIFICIL");
        TareaData hecha = tareaService.nuevaTareaUsuario(usuarioId, "Hecha", "ALTA", "DIFICIL");
        TareaData otraPrioridad = tareaService.nuevaTareaUsuario(usuarioId, "Otra prioridad", "BAJA", "DIFICIL");
        TareaData otraDificultad = tareaService.nuevaTareaUsuario(usuarioId, "Otra dificultad", "ALTA", "FACIL");
        tareaService.nuevaTareaUsuario(usuarioId, "Sin etiqueta", "ALTA", "DIFICIL");
        tareaService.cambiarEstadoCompletada(hecha.getId());
        for (TareaData tarea : Arrays.asList(buscada, hecha, otraPrioridad, otraDificultad)) {
            etiquetaService.asignarEtiquetaATarea(tarea.getId(), casa.getId());
        }

        // WHEN, THEN
        // Cada filtro se combina con el de la etiqueta
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "completadas", "TODAS", "TODAS", casa.getId(), "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Hecha");
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "BAJA", "TODAS", casa.getId(), "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Otra prioridad");
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "FACIL", casa.getId(), "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Otra dificultad");

        // Y también todos a la vez
        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "pendientes", "ALTA", "DIFICIL", casa.getId(), "RECIENTES"))
                .extracting(TareaData::getTitulo).containsExactly("Buscada");
    }

    @Test
    public void testFiltrarPorEtiquetaNoValidaLanzaExcepcion() {
        // GIVEN
        // Una etiqueta que pertenece a otro usuario
        Long usuarioId = addUsuarioTareasBD().get("usuarioId");
        UsuarioData otroUsuario = new UsuarioData();
        otroUsuario.setEmail("otro@ua");
        otroUsuario.setPassword("123");
        otroUsuario = usuarioService.registrar(otroUsuario);
        EtiquetaData ajena = etiquetaService.nuevaEtiquetaUsuario(otroUsuario.getId(), "Ajena", "#28a745");

        // WHEN, THEN
        // No se puede filtrar ni por ella ni por una que no existe
        assertThatThrownBy(() -> tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", ajena.getId(), "RECIENTES"))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", 9999L, "RECIENTES"))
                .isInstanceOf(TareaServiceException.class);
    }

    @Test
    public void testEstadisticasUsuarioSinTareasYConProgresoCoherente() {
        UsuarioData usuarioVacio = new UsuarioData();
        usuarioVacio.setEmail("vacio.stats@ua.es");
        usuarioVacio.setPassword("123");
        usuarioVacio = usuarioService.registrar(usuarioVacio);

        EstadisticasTareaData statsVacio = tareaService.obtenerEstadisticasUsuario(usuarioVacio.getId());
        assertThat(statsVacio.getTotalTareas()).isEqualTo(0);
        assertThat(statsVacio.getTareasCompletadas()).isEqualTo(0);
        assertThat(statsVacio.getTareasPendientes()).isEqualTo(0);
        assertThat(statsVacio.getPorcentajeCompletadas()).isEqualTo(0);
        assertThat(statsVacio.getProgresoMedio()).isEqualTo(0);
        assertThat(statsVacio.getTotalSubtareas()).isEqualTo(0);
        assertThat(statsVacio.getSubtareasCompletadas()).isEqualTo(0);
        assertThat(statsVacio.getSubtareasPendientes()).isEqualTo(0);

        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tarea1Id = ids.get("tareaId");

        tareaService.cambiarEstadoCompletada(tarea1Id);

        EstadisticasTareaData stats = tareaService.obtenerEstadisticasUsuario(usuarioId);
        assertThat(stats.getTotalTareas()).isEqualTo(2);
        assertThat(stats.getTareasCompletadas()).isEqualTo(1);
        assertThat(stats.getTareasPendientes()).isEqualTo(1);
        assertThat(stats.getTareasCompletadas() + stats.getTareasPendientes()).isEqualTo(stats.getTotalTareas());
        assertThat(stats.getPorcentajeCompletadas()).isEqualTo(50);
        assertThat(stats.getProgresoMedio()).isEqualTo(50);
    }

    @Test
    public void crearTareaConIAEnLenguajeNaturalGeneraTareaYSubtareas() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.user@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        String prompt = "Urgente y complejo: preparar presentación del proyecto final con pasos: " +
                "diseñar diapositivas, preparar demo en vivo y ensayar exposición";

        TareaData tareaCreada = tareaService.crearTareaConIA(usuario.getId(), prompt);

        assertThat(tareaCreada).isNotNull();
        assertThat(tareaCreada.getId()).isNotNull();
        assertThat(tareaCreada.getTitulo()).isNotBlank();
        assertThat(tareaCreada.getPrioridad()).isEqualTo("ALTA");
        assertThat(tareaCreada.getDificultad()).isEqualTo("DIFICIL");
        assertThat(tareaCreada.getProgreso()).isEqualTo(0);
        assertThat(tareaCreada.isCompletada()).isFalse();

        List<SubtareaData> subtareas = tareaService.subtareasDeTarea(tareaCreada.getId());
        assertThat(subtareas).hasSize(2);
        assertThat(subtareas).extracting(SubtareaData::getTitulo)
                .containsExactly("Diseñar diapositivas", "Preparar demo en vivo y ensayar exposición");
    }

    @Test
    public void crearTareaConIASinPasosExplicitosCreaTareaSimplePorDefecto() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.simple@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.crearTareaConIA(usuario.getId(), "Revisar correos pendientes de la semana");

        assertThat(tarea).isNotNull();
        assertThat(tarea.getId()).isNotNull();
        assertThat(tarea.getTitulo()).isEqualTo("Revisar correos pendientes de la semana");
        assertThat(tarea.getPrioridad()).isEqualTo("MEDIA");
        assertThat(tarea.getDificultad()).isEqualTo("MEDIA");
        assertThat(tarea.getProgreso()).isEqualTo(0);
        assertThat(tarea.isCompletada()).isFalse();
        assertThat(tarea.getFechaInicio()).isNotNull();
        assertThat(tareaService.subtareasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void crearTareaConIAInfierePrioridadBajaYDificultadFacil() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.baja.facil@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.crearTareaConIA(
                usuario.getId(),
                "Sencillo y sin prisa: ordenar carpeta de descargas"
        );

        assertThat(tarea.getTitulo()).isEqualTo("Ordenar carpeta de descargas");
        assertThat(tarea.getPrioridad()).isEqualTo("BAJA");
        assertThat(tarea.getDificultad()).isEqualTo("FACIL");
        assertThat(tareaService.subtareasDeTarea(tarea.getId())).isEmpty();
    }

    @Test
    public void crearTareaConIAExtraeSubtareasConDistintosSeparadoresYConservaConectoresInternos() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.separadores@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.crearTareaConIA(
                usuario.getId(),
                "Importante: organizar viaje de equipo incluyendo: reservar vuelos; buscar hotel, pruebas y validación"
        );

        assertThat(tarea.getTitulo()).isEqualTo("Organizar viaje de equipo");
        assertThat(tarea.getPrioridad()).isEqualTo("ALTA");
        assertThat(tarea.getDificultad()).isEqualTo("MEDIA");

        List<SubtareaData> subtareas = tareaService.subtareasDeTarea(tarea.getId());
        assertThat(subtareas).hasSize(3);
        assertThat(subtareas).extracting(SubtareaData::getTitulo)
                .containsExactly(
                        "Reservar vuelos",
                        "Buscar hotel",
                        "Pruebas y validación"
                );
        assertThat(subtareas).allMatch(s -> !s.isCompletada());
    }

    @Test
    public void crearTareaConIAIgnoraSubtareasVaciasYActualizaProgresoAlCompletarlas() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.progreso@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.crearTareaConIA(
                usuario.getId(),
                "Difícil: desplegar release en producción con pasos: generar backup, , ejecutar migración y verificar logs"
        );

        assertThat(tarea.getDificultad()).isEqualTo("DIFICIL");
        List<SubtareaData> subtareas = tareaService.subtareasDeTarea(tarea.getId());
        assertThat(subtareas).hasSize(2);
        assertThat(subtareas).extracting(SubtareaData::getTitulo)
                .containsExactly("Generar backup", "Ejecutar migración y verificar logs");
        assertThat(tarea.getProgreso()).isEqualTo(0);

        tareaService.alternarSubtarea(subtareas.get(0).getId());
        TareaData trasUna = tareaService.findById(tarea.getId());
        assertThat(trasUna.getProgreso()).isEqualTo(50);
        assertThat(trasUna.isCompletada()).isFalse();

        tareaService.alternarSubtarea(subtareas.get(1).getId());
        TareaData trasTodas = tareaService.findById(tarea.getId());
        assertThat(trasTodas.getProgreso()).isEqualTo(100);
        assertThat(trasTodas.isCompletada()).isTrue();
    }

    @Test
    public void crearTareaConIAConPromptVacioNuloOUsuarioInexistenteLanzaExcepcion() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.error@ua.es");
        usuario.setPassword("123");
        Long usuarioId = usuarioService.registrar(usuario).getId();

        assertThatThrownBy(() -> tareaService.crearTareaConIA(usuarioId, ""))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.crearTareaConIA(usuarioId, "   \n\t  "))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.crearTareaConIA(usuarioId, null))
                .isInstanceOf(TareaServiceException.class);

        assertThatThrownBy(() -> tareaService.crearTareaConIA(999999L, "Preparar reunión con equipo"))
                .isInstanceOf(TareaServiceException.class);

        assertThat(tareaService.allTareasUsuario(usuarioId)).isEmpty();
    }

    @Test
    public void crearTareaConIAConTextoMuyLargoAcotaElTitulo() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.largo@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        String promptLargo = "Preparar toda la documentación técnica de arquitectura, diagramas de despliegue, " +
                "manual de usuario y pruebas de carga antes de la reunión trimestral del departamento";

        TareaData tarea = tareaService.crearTareaConIA(usuario.getId(), promptLargo);

        assertThat(tarea.getTitulo().length()).isLessThanOrEqualTo(80);
        assertThat(tarea.getTitulo()).endsWith("...");
    }

    @Test
    public void crearTareaConIANoConfundePalabrasParcialesComoHoyoConHoy() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.palabras@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        TareaData tarea = tareaService.crearTareaConIA(usuario.getId(), "Tapar el hoyo del jardín");

        assertThat(tarea.getPrioridad()).isEqualTo("MEDIA");
    }

    @Test
    public void limpiarTituloConservaPalabrasInicialesNormalesYQuitaPrefijosCompuestos() {
        String limpioCompuesto = ReflectionTestUtils.invokeMethod(
                generadorTareasIAService,
                "limpiarTitulo",
                "Sencillo y sin prisa: ordenar carpeta de descargas"
        );
        assertThat(limpioCompuesto).isEqualTo("Ordenar carpeta de descargas");

        String limpioHoy = ReflectionTestUtils.invokeMethod(
                generadorTareasIAService,
                "limpiarTitulo",
                "Hoy toca revisar el informe mensual"
        );
        assertThat(limpioHoy).isEqualTo("Hoy toca revisar el informe mensual");

        String limpioPreparar = ReflectionTestUtils.invokeMethod(
                generadorTareasIAService,
                "limpiarTitulo",
                "Preparar presentación del cliente"
        );
        assertThat(limpioPreparar).isEqualTo("Preparar presentación del cliente");
    }

    @Test
    public void crearTareaConIADesdeApiExternaParseaJsonEnBloqueMarkdownYAcotaLimites() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.api.ok@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        ClientHttpRequestFactory originalFactory = iaRestTemplate.getRequestFactory();
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(iaRestTemplate);
        ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "clave-secreta-test");

        String tituloLargo = "Título generado por la inteligencia artificial que supera claramente el límite de ochenta caracteres permitidos";
        String respuestaGemini = "{"
                + "\"candidates\":[{"
                + "\"content\":{\"parts\":[{\"text\":"
                + "\"```json\\n{\\\"titulo\\\":\\\"" + tituloLargo + "\\\",\\\"prioridad\\\":\\\"alta\\\",\\\"dificultad\\\":\\\"dificil\\\","
                + "\\\"subtareas\\\":[\\\"Paso 1\\\",\\\"Paso 2\\\",\\\"Paso 3\\\",\\\"Paso 4\\\",\\\"Paso 5\\\",\\\"Paso 6\\\",\\\"Paso 7\\\",\\\"Paso 8\\\",\\\"Paso 9\\\",\\\"Paso 10\\\",\\\"Paso 11\\\"]}\\n```\""
                + "}]}"
                + "}]"
                + "}";

        try {
            mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header("x-goog-api-key", "clave-secreta-test"))
                    .andRespond(withSuccess(respuestaGemini, MediaType.APPLICATION_JSON));

            TareaData tarea = tareaService.crearTareaConIA(usuario.getId(), "Planificar lanzamiento");

            assertThat(tarea.getTitulo().length()).isLessThanOrEqualTo(80);
            assertThat(tarea.getTitulo()).endsWith("...");
            assertThat(tarea.getPrioridad()).isEqualTo("ALTA");
            assertThat(tarea.getDificultad()).isEqualTo("DIFICIL");
            assertThat(tareaService.subtareasDeTarea(tarea.getId())).hasSize(10);
            mockServer.verify();
        } finally {
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "");
            iaRestTemplate.setRequestFactory(originalFactory);
        }
    }

    @Test
    public void crearTareaConIAConProveedorOpenAiParseaRespuestaYSubtareas() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.openai.ok@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        ClientHttpRequestFactory originalFactory = iaRestTemplate.getRequestFactory();
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(iaRestTemplate);

        Object prevProvider = ReflectionTestUtils.getField(generadorTareasIAService, "provider");
        Object prevApiUrl = ReflectionTestUtils.getField(generadorTareasIAService, "apiUrl");
        Object prevModel = ReflectionTestUtils.getField(generadorTareasIAService, "model");
        Object prevApiKey = ReflectionTestUtils.getField(generadorTareasIAService, "apiKey");

        String urlOpenAi = "https://api.groq.com/openai/v1/chat/completions";
        String respuestaOpenAi = "{"
                + "\"choices\":[{"
                + "\"message\":{\"content\":"
                + "\"```json\\n{\\\"titulo\\\":\\\"Revisar pull request\\\",\\\"prioridad\\\":\\\"alta\\\",\\\"dificultad\\\":\\\"media\\\","
                + "\\\"subtareas\\\":[\\\"Comprobar tests\\\",\\\"Revisar diff\\\"]}\\n```\""
                + "}"
                + "}]"
                + "}";

        try {
            ReflectionTestUtils.setField(generadorTareasIAService, "provider", "openai");
            ReflectionTestUtils.setField(generadorTareasIAService, "apiUrl", urlOpenAi);
            ReflectionTestUtils.setField(generadorTareasIAService, "model", "openai/gpt-oss-20b");
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "gsk-test-openai-key");

            mockServer.expect(requestTo(urlOpenAi))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header("Authorization", "Bearer gsk-test-openai-key"))
                    .andRespond(withSuccess(respuestaOpenAi, MediaType.APPLICATION_JSON));

            TareaData tarea = tareaService.crearTareaConIA(usuario.getId(), "Revisar pull request del equipo");

            assertThat(tarea.getTitulo()).isEqualTo("Revisar pull request");
            assertThat(tarea.getPrioridad()).isEqualTo("ALTA");
            assertThat(tarea.getDificultad()).isEqualTo("MEDIA");
            assertThat(tareaService.subtareasDeTarea(tarea.getId()))
                    .extracting(SubtareaData::getTitulo)
                    .containsExactly("Comprobar tests", "Revisar diff");
            mockServer.verify();
        } finally {
            ReflectionTestUtils.setField(generadorTareasIAService, "provider", prevProvider);
            ReflectionTestUtils.setField(generadorTareasIAService, "apiUrl", prevApiUrl);
            ReflectionTestUtils.setField(generadorTareasIAService, "model", prevModel);
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", prevApiKey);
            iaRestTemplate.setRequestFactory(originalFactory);
        }
    }

    @Test
    public void crearTareaConIAConError401ORespuestaVaciaUsaRespaldoLocal() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.api.fallback@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        ClientHttpRequestFactory originalFactory = iaRestTemplate.getRequestFactory();
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(iaRestTemplate);
        ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "clave-secreta-test");

        try {
            mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                    .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

            TareaData tarea401 = tareaService.crearTareaConIA(usuario.getId(), "Urgente: revisar factura");
            assertThat(tarea401.getTitulo()).isEqualTo("Revisar factura");
            assertThat(tarea401.getPrioridad()).isEqualTo("ALTA");

            mockServer.reset();
            mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                    .andRespond(withSuccess("{\"candidates\":[]}", MediaType.APPLICATION_JSON));

            TareaData tareaVacia = tareaService.crearTareaConIA(usuario.getId(), "Sencillo: ordenar escritorio");
            assertThat(tareaVacia.getTitulo()).isEqualTo("Ordenar escritorio");
            assertThat(tareaVacia.getDificultad()).isEqualTo("FACIL");

            mockServer.verify();
        } finally {
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "");
            iaRestTemplate.setRequestFactory(originalFactory);
        }
    }

    @Test
    public void testTareaDataIndicaSiLaTareaEstaVencida() {
        // GIVEN
        // Un usuario con dos tareas: una creada hace 10 días con fecha de fin ayer,
        // y otra con fecha de fin hoy,

        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long idAtrasada = ids.get("tareaId");
        Long idVenceHoy = tareaService.nuevaTareaUsuario(usuarioId, "Entregar práctica 5").getId();

        // (la fecha de creación se fija con el repositorio, porque el servicio
        // no permite una fecha de fin anterior a la de creación, que es hoy)
        Tarea atrasada = tareaRepository.findById(idAtrasada).get();
        atrasada.setFechaInicio(LocalDate.now().minusDays(10));
        atrasada.setFechaFin(LocalDate.now().minusDays(1));
        tareaRepository.save(atrasada);
        tareaService.actualizarFechaFinTarea(idVenceHoy, LocalDate.now());

        // WHEN, THEN
        // la tarea atrasada está vencida y la que vence hoy no,

        assertThat(tareaService.findById(idAtrasada).isVencida()).isTrue();
        assertThat(tareaService.findById(idVenceHoy).isVencida()).isFalse();

        // y al completar la tarea atrasada deja de estar vencida,

        tareaService.cambiarEstadoCompletada(idAtrasada);
        assertThat(tareaService.findById(idAtrasada).isVencida()).isFalse();

        // también en el listado de tareas del usuario.

        assertThat(tareaService.allTareasUsuario(usuarioId))
                .noneMatch(TareaData::isVencida);
    }

    @Test
    public void crearTareaConIAAutodetectaGroqYOpenAiPorPrefijoDeClave() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("ia.autodetect@ua.es");
        usuario.setPassword("123");
        usuario = usuarioService.registrar(usuario);

        ClientHttpRequestFactory originalFactory = iaRestTemplate.getRequestFactory();
        MockRestServiceServer mockServer = MockRestServiceServer.createServer(iaRestTemplate);

        Object prevProvider = ReflectionTestUtils.getField(generadorTareasIAService, "provider");
        Object prevApiUrl = ReflectionTestUtils.getField(generadorTareasIAService, "apiUrl");
        Object prevModel = ReflectionTestUtils.getField(generadorTareasIAService, "model");
        Object prevApiKey = ReflectionTestUtils.getField(generadorTareasIAService, "apiKey");

        String respuestaGroq = "{\"choices\":[{\"message\":{\"content\":"
                + "\"{\\\"titulo\\\":\\\"Revisar despliegue en Groq\\\",\\\"prioridad\\\":\\\"ALTA\\\",\\\"dificultad\\\":\\\"MEDIA\\\",\\\"subtareas\\\":[\\\"Mirar logs\\\"]}\"}}]}";

        String respuestaOpenAi = "{\"choices\":[{\"message\":{\"content\":"
                + "\"{\\\"titulo\\\":\\\"Preparar informe OpenAI\\\",\\\"prioridad\\\":\\\"MEDIA\\\",\\\"dificultad\\\":\\\"FACIL\\\",\\\"subtareas\\\":[]}\"}}]}";

        try {
            // Simulamos que application.properties apunta a Gemini por defecto
            ReflectionTestUtils.setField(generadorTareasIAService, "provider", "gemini");
            ReflectionTestUtils.setField(generadorTareasIAService, "apiUrl", "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent");
            ReflectionTestUtils.setField(generadorTareasIAService, "model", "gemini-2.0-flash");

            // 1. Clave de Groq (gsk_...) -> debe redirigir automáticamente a api.groq.com
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "gsk_clave_groq_autodetectada");
            mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header("Authorization", "Bearer gsk_clave_groq_autodetectada"))
                    .andRespond(withSuccess(respuestaGroq, MediaType.APPLICATION_JSON));

            TareaData tareaGroq = tareaService.crearTareaConIA(usuario.getId(), "Revisar despliegue");
            assertThat(tareaGroq.getTitulo()).isEqualTo("Revisar despliegue en Groq");
            assertThat(tareaGroq.getPrioridad()).isEqualTo("ALTA");
            assertThat(tareaService.subtareasDeTarea(tareaGroq.getId()))
                    .extracting(SubtareaData::getTitulo)
                    .containsExactly("Mirar logs");

            // 2. Clave de OpenAI (sk-...) -> debe redirigir automáticamente a api.openai.com
            mockServer.reset();
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", "sk-clave-openai-autodetectada");
            mockServer.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header("Authorization", "Bearer sk-clave-openai-autodetectada"))
                    .andRespond(withSuccess(respuestaOpenAi, MediaType.APPLICATION_JSON));

            TareaData tareaOpenAi = tareaService.crearTareaConIA(usuario.getId(), "Preparar informe");
            assertThat(tareaOpenAi.getTitulo()).isEqualTo("Preparar informe OpenAI");
            assertThat(tareaOpenAi.getDificultad()).isEqualTo("FACIL");

            mockServer.verify();
        } finally {
            ReflectionTestUtils.setField(generadorTareasIAService, "provider", prevProvider);
            ReflectionTestUtils.setField(generadorTareasIAService, "apiUrl", prevApiUrl);
            ReflectionTestUtils.setField(generadorTareasIAService, "model", prevModel);
            ReflectionTestUtils.setField(generadorTareasIAService, "apiKey", prevApiKey);
            iaRestTemplate.setRequestFactory(originalFactory);
        }
    }

    @Test
    public void moverAPapeleraOcultaTareaDeActivasYLaMuestraEnPapelera() {
        // GIVEN
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId"); // "Lavar coche"

        // WHEN
        TareaData enPapelera = tareaService.moverAPapelera(tareaId);

        // THEN
        assertThat(enPapelera.isEliminada()).isTrue();
        assertThat(enPapelera.getFechaEliminacion()).isNotNull();

        assertThat(tareaService.listarTareasPapelera(usuarioId))
                .extracting(TareaData::getTitulo)
                .containsExactly("Lavar coche");

        assertThat(tareaService.allTareasUsuario(usuarioId))
                .extracting(TareaData::getTitulo)
                .containsExactly("Renovar DNI");

        assertThat(tareaService.allTareasUsuarioFiltradasYOrdenadas(
                usuarioId, "todas", "TODAS", "TODAS", "RECIENTES"))
                .extracting(TareaData::getTitulo)
                .containsExactly("Renovar DNI");

        assertThat(tareaService.contarTareasPorEstado(usuarioId, false)).isEqualTo(1);
    }

    @Test
    public void restaurarTareaLaDevuelveAlListadoActivoYSaleDeLaPapelera() {
        // GIVEN
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaId = ids.get("tareaId"); // "Lavar coche"
        tareaService.moverAPapelera(tareaId);

        // WHEN
        TareaData restaurada = tareaService.restaurarTarea(tareaId);

        // THEN
        assertThat(restaurada.isEliminada()).isFalse();
        assertThat(restaurada.getFechaEliminacion()).isNull();
        assertThat(tareaService.listarTareasPapelera(usuarioId)).isEmpty();
        assertThat(tareaService.allTareasUsuario(usuarioId))
                .extracting(TareaData::getTitulo)
                .containsExactly("Lavar coche", "Renovar DNI");
    }

    @Test
    public void vaciarPapeleraSoloEliminaTareasDescartadasDelUsuario() {
        // GIVEN
        Map<String, Long> ids = addUsuarioTareasBD();
        Long usuarioId = ids.get("usuarioId");
        Long tareaDescartadaId = ids.get("tareaId");
        tareaService.moverAPapelera(tareaDescartadaId);

        // Otro usuario con su propia tarea en papelera
        UsuarioData otro = new UsuarioData();
        otro.setEmail("otro.papelera@ua");
        otro.setPassword("123");
        Long otroId = usuarioService.registrar(otro).getId();
        Long tareaOtroId = tareaService.nuevaTareaUsuario(otroId, "Tarea otro usuario").getId();
        tareaService.moverAPapelera(tareaOtroId);

        // WHEN
        tareaService.vaciarPapelera(usuarioId);

        // THEN
        assertThat(tareaService.listarTareasPapelera(usuarioId)).isEmpty();
        assertThat(tareaService.findById(tareaDescartadaId)).isNull();
        assertThat(tareaService.allTareasUsuario(usuarioId))
                .extracting(TareaData::getTitulo)
                .containsExactly("Renovar DNI");
        // La papelera del otro usuario sigue intacta
        assertThat(tareaService.listarTareasPapelera(otroId)).hasSize(1);
    }

    @Test
    public void operacionesPapeleraConIdsInexistentesLanzanExcepcion() {
        assertThatThrownBy(() -> tareaService.moverAPapelera(99999L))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> tareaService.restaurarTarea(99999L))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> tareaService.vaciarPapelera(99999L))
                .isInstanceOf(TareaServiceException.class);
        assertThatThrownBy(() -> tareaService.listarTareasPapelera(99999L))
                .isInstanceOf(TareaServiceException.class);
    }
}
