package madstodolist.service;

import madstodolist.dto.EstadisticasTareaData;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.model.Etiqueta;
import madstodolist.model.Subtarea;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.SubtareaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import madstodolist.dto.TareaGeneradaIAData;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TareaService {

    Logger logger = LoggerFactory.getLogger(TareaService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private SubtareaRepository subtareaRepository;
    @Autowired
    private EtiquetaService etiquetaService;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private GeneradorTareasIAService generadorTareasIAService;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private static final Set<String> PRIORIDADES_VALIDAS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("ALTA", "MEDIA", "BAJA")));

    private static final Set<String> DIFICULTADES_VALIDAS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("FACIL", "MEDIA", "DIFICIL")));

    private static final Comparator<TareaData> POR_ID_DESC =
            Comparator.comparing(TareaData::getId, Comparator.nullsLast(Comparator.reverseOrder()));

    private String normalizarYValidarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.trim().isEmpty()) {
            return null;
        }
        String normalizada = prioridad.trim().toUpperCase();
        if (!PRIORIDADES_VALIDAS.contains(normalizada)) {
            throw new TareaServiceException("Prioridad no válida: " + prioridad);
        }
        return normalizada;
    }

    private String normalizarYValidarDificultad(String dificultad) {
        if (dificultad == null || dificultad.trim().isEmpty()) {
            return null;
        }
        String normalizada = dificultad.trim().toUpperCase();
        if (!DIFICULTADES_VALIDAS.contains(normalizada)) {
            throw new TareaServiceException("Dificultad no válida: " + dificultad);
        }
        return normalizada;
    }

    private int pesoPrioridad(String prioridad) {
        if ("ALTA".equals(prioridad)) return 3;
        if ("MEDIA".equals(prioridad)) return 2;
        if ("BAJA".equals(prioridad)) return 1;
        return 0;
    }

    private int pesoDificultad(String dificultad) {
        if ("DIFICIL".equals(dificultad)) return 3;
        if ("MEDIA".equals(dificultad)) return 2;
        if ("FACIL".equals(dificultad)) return 1;
        return 0;
    }

    private TareaData mapearTarea(Tarea tarea) {
        TareaData dto = modelMapper.map(tarea, TareaData.class);
        dto.setVencida(tarea.isVencida(LocalDate.now()));
        if (tarea.getId() != null) {
            List<SubtareaData> subs = subtareaRepository.findByTareaIdOrderByIdAsc(tarea.getId())
                    .stream()
                    .map(s -> modelMapper.map(s, SubtareaData.class))
                    .collect(Collectors.toList());
            dto.setSubtareas(subs);
        }
        // Etiquetas de la tarea ordenadas por nombre, para mostrarlas como badges
        dto.setEtiquetas(tarea.getEtiquetas().stream()
                .sorted(Comparator.comparing(Etiqueta::getNombre))
                .map(e -> modelMapper.map(e, EtiquetaData.class))
                .collect(Collectors.toList()));
        return dto;
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, null, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, String prioridad) {
        return nuevaTareaUsuario(idUsuario, tituloTarea, prioridad, null);
    }

    @Transactional
    public TareaData nuevaTareaUsuario(Long idUsuario, String tituloTarea, String prioridad, String dificultad) {
        logger.debug("Añadiendo tarea " + tituloTarea + " con prioridad " + prioridad + " y dificultad " + dificultad + " al usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al crear tarea " + tituloTarea);
        }
        String prioridadValida = normalizarYValidarPrioridad(prioridad);
        String dificultadValida = normalizarYValidarDificultad(dificultad);
        Tarea tarea = new Tarea(usuario, tituloTarea);
        if (prioridadValida != null) {
            tarea.setPrioridad(prioridadValida);
        }
        if (dificultadValida != null) {
            tarea.setDificultad(dificultadValida);
        }
        if (tarea.getFechaInicio() == null) {
            tarea.setFechaInicio(LocalDate.now());
        }

        tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las tareas del usuario " + idUsuario);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }
        return usuario.getTareas().stream()
                .filter(t -> !t.isEliminada())
                .map(this::mapearTarea)
                .sorted(Comparator.comparing(TareaData::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioPorEstadoYPrioridad(Long idUsuario, String estado, String prioridad) {
        logger.debug("Devolviendo tareas del usuario " + idUsuario + " con estado=" + estado + " y prioridad=" + prioridad);
        String prioridadNorm = (prioridad == null) ? "" : prioridad.trim();
        if (prioridadNorm.isEmpty() || prioridadNorm.equalsIgnoreCase("todas")) {
            return allTareasUsuarioPorEstado(idUsuario, estado);
        }

        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }

        String prioridadValida = normalizarYValidarPrioridad(prioridadNorm);
        String estadoNorm = (estado == null) ? "" : estado.trim();

        List<Tarea> tareas;
        if (estadoNorm.equalsIgnoreCase("completadas")) {
            tareas = tareaRepository.findByUsuarioIdAndCompletadaAndPrioridadAndEliminadaFalseOrderByIdAsc(idUsuario, true, prioridadValida);
        } else if (estadoNorm.equalsIgnoreCase("pendientes")) {
            tareas = tareaRepository.findByUsuarioIdAndCompletadaAndPrioridadAndEliminadaFalseOrderByIdAsc(idUsuario, false, prioridadValida);
        } else {
            tareas = tareaRepository.findByUsuarioIdAndPrioridadAndEliminadaFalseOrderByIdAsc(idUsuario, prioridadValida);
        }

        return tareas.stream()
                .map(this::mapearTarea)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioFiltradasYOrdenadas(Long idUsuario, String estado, String prioridad, String dificultad, String orden) {
        return allTareasUsuarioFiltradasYOrdenadas(idUsuario, estado, prioridad, dificultad, null, orden);
    }

    // Si idEtiqueta es null no se filtra por etiqueta
    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioFiltradasYOrdenadas(Long idUsuario, String estado, String prioridad, String dificultad, Long idEtiqueta, String orden) {
        logger.debug("Filtrando y ordenando tareas de usuario " + idUsuario + " estado=" + estado + " prioridad=" + prioridad + " dificultad=" + dificultad + " etiqueta=" + idEtiqueta + " orden=" + orden);
        List<TareaData> tareas = allTareasUsuarioPorEstadoYPrioridad(idUsuario, estado, prioridad);

        String dificultadNorm = (dificultad == null) ? "" : dificultad.trim();
        if (!dificultadNorm.isEmpty() && !dificultadNorm.equalsIgnoreCase("todas")) {
            String dificultadValida = normalizarYValidarDificultad(dificultadNorm);
            tareas = tareas.stream()
                    .filter(t -> dificultadValida.equals(t.getDificultad()))
                    .collect(Collectors.toList());
        }

        if (idEtiqueta != null) {
            comprobarEtiquetaDeUsuario(idEtiqueta, idUsuario);
            tareas = tareas.stream()
                    .filter(t -> tieneEtiqueta(t, idEtiqueta))
                    .collect(Collectors.toList());
        }

        String ordenNorm = (orden == null) ? "RECIENTES" : orden.trim().toUpperCase();
        Comparator<TareaData> comparador;
        if ("DIFICULTAD".equals(ordenNorm)) {
            comparador = Comparator.comparingInt((TareaData t) -> pesoDificultad(t.getDificultad()))
                    .reversed()
                    .thenComparing(POR_ID_DESC);
        } else if ("PRIORIDAD".equals(ordenNorm)) {
            comparador = Comparator.comparingInt((TareaData t) -> pesoPrioridad(t.getPrioridad()))
                    .reversed()
                    .thenComparing(POR_ID_DESC);
        } else {
            comparador = POR_ID_DESC;
        }
        tareas.sort(comparador);

        return tareas;
    }

    private void comprobarEtiquetaDeUsuario(Long idEtiqueta, Long idUsuario) {
        boolean esSuya = etiquetaService.allEtiquetasUsuario(idUsuario).stream()
                .anyMatch(e -> idEtiqueta.equals(e.getId()));
        if (!esSuya) {
            throw new TareaServiceException("El usuario " + idUsuario + " no tiene ninguna etiqueta con id " + idEtiqueta);
        }
    }

    private boolean tieneEtiqueta(TareaData tarea, Long idEtiqueta) {
        return tarea.getEtiquetas().stream().anyMatch(e -> idEtiqueta.equals(e.getId()));
    }

    @Transactional(readOnly = true)
    public TareaData findById(Long tareaId) {
        logger.debug("Buscando tarea " + tareaId);
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        if (tarea == null) return null;
        return mapearTarea(tarea);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo) {
        return modificaTarea(idTarea, nuevoTitulo, null, null);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, String nuevaPrioridad) {
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, null);
    }

    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, String nuevaPrioridad, String nuevaDificultad) {
        logger.debug("Modificando tarea " + idTarea + " - " + nuevoTitulo + " - prioridad " + nuevaPrioridad + " - dificultad " + nuevaDificultad);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        String prioridadValida = normalizarYValidarPrioridad(nuevaPrioridad);
        String dificultadValida = normalizarYValidarDificultad(nuevaDificultad);
        tarea.setTitulo(nuevoTitulo);
        if (prioridadValida != null) {
            tarea.setPrioridad(prioridadValida);
        }
        if (dificultadValida != null) {
            tarea.setDificultad(dificultadValida);
        }
        tarea = tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    // Modifica los datos de la tarea y sus etiquetas en una única transacción:
    // si algo no es válido no se guarda ningún cambio
    @Transactional
    public TareaData modificaTarea(Long idTarea, String nuevoTitulo, String nuevaPrioridad, String nuevaDificultad,
                                   List<Long> idsEtiquetas) {
        etiquetaService.actualizarEtiquetasTarea(idTarea, idsEtiquetas);
        return modificaTarea(idTarea, nuevoTitulo, nuevaPrioridad, nuevaDificultad);
    }

    @Transactional
    public void borraTarea(Long idTarea) {
        logger.debug("Borrando tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        tareaRepository.delete(tarea);
    }

    @Transactional
    public boolean usuarioContieneTarea(Long usuarioId, Long tareaId) {
        Tarea tarea = tareaRepository.findById(tareaId).orElse(null);
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (tarea == null || usuario == null) {
            throw new TareaServiceException("No existe tarea o usuario id");
        }
        return usuario.getTareas().contains(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaData> allTareasUsuarioPorEstado(Long idUsuario, String estado) {
        logger.debug("Devolviendo tareas del usuario " + idUsuario + " con estado " + estado);
        String estadoNorm = (estado == null) ? "" : estado.trim();
        if (estadoNorm.isEmpty() || estadoNorm.equalsIgnoreCase("todas")) {
            return allTareasUsuario(idUsuario);
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar tareas ");
        }
        boolean completada;
        if (estadoNorm.equalsIgnoreCase("completadas")) {
            completada = true;
        } else if (estadoNorm.equalsIgnoreCase("pendientes")) {
            completada = false;
        } else {
            return allTareasUsuario(idUsuario);
        }
        return tareaRepository.findByUsuarioIdAndCompletadaAndEliminadaFalseOrderByIdAsc(idUsuario, completada)
                .stream()
                .map(this::mapearTarea)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long contarTareasPorEstado(Long idUsuario, boolean completada) {
        logger.debug("Contando tareas del usuario " + idUsuario + " con completada=" + completada);
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al contar tareas");
        }
        return tareaRepository.countByUsuarioIdAndCompletadaAndEliminadaFalse(idUsuario, completada);
    }

    @Transactional
    public TareaData actualizarProgreso(Long idTarea, Integer nuevoProgreso) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("Tarea no encontrada"));

        int valor = (nuevoProgreso == null) ? 0 : Math.max(0, Math.min(100, nuevoProgreso));
        tarea.setProgreso(valor);
        tarea.setCompletada(valor == 100);

        tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    @Transactional
    public TareaData cambiarEstadoCompletada(Long idTarea) {
        logger.debug("Cambiando estado completada de tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        boolean nuevoEstado = !tarea.isCompletada();
        tarea.setCompletada(nuevoEstado);
        if (nuevoEstado) {
            tarea.setProgreso(100);
        } else if (tarea.getProgreso() != null && tarea.getProgreso() == 100) {
            tarea.setProgreso(0);
        }
        tarea = tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    private void recalcularProgresoDesdeSubtareas(Tarea tarea) {
        List<Subtarea> subs = subtareaRepository.findByTareaIdOrderByIdAsc(tarea.getId());
        if (subs.isEmpty()) {
            return;
        }
        long completadas = subs.stream().filter(Subtarea::isCompletada).count();
        int porcentaje = (int) ((completadas * 100L) / subs.size());
        tarea.setProgreso(porcentaje);
        tarea.setCompletada(porcentaje == 100);
        tareaRepository.save(tarea);
    }

    @Transactional(readOnly = true)
    public SubtareaData findSubtareaById(Long idSubtarea) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea).orElse(null);
        if (subtarea == null) return null;
        return modelMapper.map(subtarea, SubtareaData.class);
    }

    @Transactional(readOnly = true)
    public List<SubtareaData> subtareasDeTarea(Long idTarea) {
        if (!tareaRepository.existsById(idTarea)) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        return subtareaRepository.findByTareaIdOrderByIdAsc(idTarea).stream()
                .map(s -> modelMapper.map(s, SubtareaData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public SubtareaData crearSubtarea(Long idTarea, String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new TareaServiceException("El título de la subtarea no puede estar vacío");
        }
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));

        Subtarea subtarea = new Subtarea(tarea, titulo.trim());
        subtarea = subtareaRepository.save(subtarea);
        recalcularProgresoDesdeSubtareas(tarea);
        return modelMapper.map(subtarea, SubtareaData.class);
    }

    @Transactional
    public SubtareaData modificarSubtarea(Long idSubtarea, String nuevoTitulo) {
        if (nuevoTitulo == null || nuevoTitulo.trim().isEmpty()) {
            throw new TareaServiceException("El título de la subtarea no puede estar vacío");
        }
        Subtarea subtarea = subtareaRepository.findById(idSubtarea)
                .orElseThrow(() -> new TareaServiceException("No existe subtarea con id " + idSubtarea));

        subtarea.setTitulo(nuevoTitulo.trim());
        subtarea = subtareaRepository.save(subtarea);
        return modelMapper.map(subtarea, SubtareaData.class);
    }

    @Transactional
    public SubtareaData alternarSubtarea(Long idSubtarea) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea)
                .orElseThrow(() -> new TareaServiceException("No existe subtarea con id " + idSubtarea));

        subtarea.setCompletada(!subtarea.isCompletada());
        subtarea = subtareaRepository.save(subtarea);
        recalcularProgresoDesdeSubtareas(subtarea.getTarea());
        return modelMapper.map(subtarea, SubtareaData.class);
    }

    @Transactional
    public Long borrarSubtarea(Long idSubtarea) {
        Subtarea subtarea = subtareaRepository.findById(idSubtarea)
                .orElseThrow(() -> new TareaServiceException("No existe subtarea con id " + idSubtarea));

        Tarea tarea = subtarea.getTarea();
        Long idUsuario = tarea.getUsuario().getId();
        tarea.getSubtareas().remove(subtarea);
        subtareaRepository.delete(subtarea);
        recalcularProgresoDesdeSubtareas(tarea);
        return idUsuario;
    }

    @Transactional
    public TareaData actualizarFechaFinTarea(Long idTarea, LocalDate fechaFin) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new TareaServiceException("No existe tarea con id " + idTarea));
        if (tarea.getFechaInicio() == null) {
            tarea.setFechaInicio(LocalDate.now());
        }
        if (fechaFin != null && fechaFin.isBefore(tarea.getFechaInicio())) {
            throw new TareaServiceException("La fecha prevista de finalización no puede ser anterior a la fecha de creación (" + tarea.getFechaInicio() + ")");
        }
        tarea.setFechaFin(fechaFin);
        tarea = tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }
    @Transactional(readOnly = true)
    public EstadisticasTareaData obtenerEstadisticasUsuario(Long idUsuario) {
        List<TareaData> tareas = allTareasUsuario(idUsuario);

        long total = tareas.size();
        long completadas = tareas.stream().filter(TareaData::isCompletada).count();
        long pendientes = total - completadas;

        int porcentajeCompletadas = (total > 0)
                ? (int) Math.round((completadas * 100.0) / total)
                : 0;

        int progresoMedio = (total > 0)
                ? (int) Math.round(tareas.stream()
                                   .mapToInt(t -> t.getProgreso() != null ? t.getProgreso() : 0)
                                   .average()
                                   .orElse(0.0))
                : 0;

        long totalSubs = 0;
        long subsCompletadas = 0;
        for (TareaData tarea : tareas) {
            if (tarea.getSubtareas() != null) {
                totalSubs += tarea.getSubtareas().size();
                subsCompletadas += tarea.getSubtareas().stream()
                        .filter(SubtareaData::isCompletada)
                        .count();
            }
        }
        long subsPendientes = totalSubs - subsCompletadas;

        EstadisticasTareaData stats = new EstadisticasTareaData();
        stats.setTotalTareas(total);
        stats.setTareasCompletadas(completadas);
        stats.setTareasPendientes(pendientes);
        stats.setPorcentajeCompletadas(porcentajeCompletadas);
        stats.setProgresoMedio(progresoMedio);
        stats.setTotalSubtareas(totalSubs);
        stats.setSubtareasCompletadas(subsCompletadas);
        stats.setSubtareasPendientes(subsPendientes);
        return stats;
    }

    public TareaData crearTareaConIA(Long idUsuario, String promptLenguajeNatural) {
        logger.debug("Generando tarea con IA para usuario {}", idUsuario);
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al crear tarea con IA");
        }

        TareaGeneradaIAData generada = generadorTareasIAService.generarDesdePrompt(promptLenguajeNatural);
        return transactionTemplate.execute(status -> {
            TareaData tareaCreada = nuevaTareaUsuario(
                    idUsuario,
                    generada.getTitulo(),
                    generada.getPrioridad(),
                    generada.getDificultad()
            );

            if (generada.getSubtareas() != null) {
                for (String tituloSubtarea : generada.getSubtareas()) {
                    if (tituloSubtarea != null && !tituloSubtarea.trim().isEmpty()) {
                        crearSubtarea(tareaCreada.getId(), tituloSubtarea.trim());
                    }
                }
            }

            return findById(tareaCreada.getId());
        });
    }

    @Transactional
    public TareaData moverAPapelera(Long idTarea) {
        logger.debug("Moviendo tarea " + idTarea + " a la papelera");
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        tarea.setEliminada(true);
        tarea.setFechaEliminacion(java.time.LocalDateTime.now());
        tarea = tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaData> listarTareasPapelera(Long idUsuario) {
        logger.debug("Listando tareas en papelera del usuario " + idUsuario);
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al listar papelera");
        }
        return tareaRepository.findByUsuarioIdAndEliminadaTrueOrderByFechaEliminacionDesc(idUsuario)
                .stream()
                .map(this::mapearTarea)
                .collect(Collectors.toList());
    }

    @Transactional
    public TareaData restaurarTarea(Long idTarea) {
        logger.debug("Restaurando tarea " + idTarea + " desde la papelera");
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new TareaServiceException("No existe tarea con id " + idTarea);
        }
        tarea.setEliminada(false);
        tarea.setFechaEliminacion(null);
        tarea = tareaRepository.save(tarea);
        return mapearTarea(tarea);
    }

    @Transactional
    public void vaciarPapelera(Long idUsuario) {
        logger.debug("Vaciando papelera del usuario " + idUsuario);
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new TareaServiceException("Usuario " + idUsuario + " no existe al vaciar papelera");
        }
        List<Tarea> descartadas = tareaRepository.findByUsuarioIdAndEliminadaTrueOrderByFechaEliminacionDesc(idUsuario);
        for (Tarea tarea : descartadas) {
            tarea.getUsuario().getTareas().remove(tarea);
            tareaRepository.delete(tarea);
        }
    }
}