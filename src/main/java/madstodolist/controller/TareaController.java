package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.EstadisticasTareaData;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EtiquetaService;
import madstodolist.service.EtiquetaServiceException;
import madstodolist.service.GeneradorTareasIAService;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import javax.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class TareaController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    EtiquetaService etiquetaService;

    @Autowired
    ManagerUserSession managerUserSession;

    @Autowired
    private GeneradorTareasIAService generadorTareasIAService;

    private static final Set<String> PRIORIDADES_FILTRO_VALIDAS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("TODAS", "ALTA", "MEDIA", "BAJA")));

    private static final Set<String> DIFICULTADES_FILTRO_VALIDAS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("TODAS", "FACIL", "MEDIA", "DIFICIL")));

    private static final Set<String> ORDENES_VALIDOS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("RECIENTES", "PRIORIDAD", "DIFICULTAD")));

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado)) {
            throw new UsuarioNoLogeadoException();
        }
    }

    private String normalizarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.trim().isEmpty()) {
            return "TODAS";
        }
        String normalizada = prioridad.trim().toUpperCase();
        return PRIORIDADES_FILTRO_VALIDAS.contains(normalizada) ? normalizada : "TODAS";
    }

    private String normalizarDificultad(String dificultad) {
        if (dificultad == null || dificultad.trim().isEmpty()) {
            return "TODAS";
        }
        String normalizada = dificultad.trim().toUpperCase();
        return DIFICULTADES_FILTRO_VALIDAS.contains(normalizada) ? normalizada : "TODAS";
    }

    // Devuelve el id de la etiqueta si es del usuario, o "TODAS" en cualquier otro caso
    private String normalizarEtiqueta(String etiqueta, Long idUsuario) {
        return etiquetaService.allEtiquetasUsuario(idUsuario).stream()
                .map(e -> e.getId().toString())
                .filter(id -> id.equals(etiqueta))
                .findFirst()
                .orElse("TODAS");
    }

    private String normalizarOrden(String orden) {
        if (orden == null || orden.trim().isEmpty()) {
            return "RECIENTES";
        }
        String normalizada = orden.trim().toUpperCase();
        return ORDENES_VALIDOS.contains(normalizada) ? normalizada : "RECIENTES";
    }

    private String construirUrlListado(Long idUsuario, String estado, String prioridad, String dificultad, String etiqueta, String orden) {
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromPath("/usuarios/{id}/tareas")
                .queryParam("estado", (estado == null || estado.trim().isEmpty()) ? "todas" : estado);
        if (!"TODAS".equals(prioridad)) {
            uriBuilder.queryParam("prioridad", prioridad);
        }
        if (!"TODAS".equals(dificultad)) {
            uriBuilder.queryParam("dificultad", dificultad);
        }
        if (!"TODAS".equals(etiqueta)) {
            uriBuilder.queryParam("etiqueta", etiqueta);
        }
        if (!"RECIENTES".equals(orden)) {
            uriBuilder.queryParam("orden", orden);
        }
        return uriBuilder.buildAndExpand(idUsuario).encode().toUriString();
    }

    @GetMapping("/usuarios/{id}/tareas/nueva")
    public String formNuevaTarea(@PathVariable(value = "id") Long idUsuario,
                                 @ModelAttribute TareaData tareaData, Model model,
                                 HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);

        if (tareaData.getPrioridad() == null) {
            tareaData.setPrioridad("MEDIA");
        }
        if (tareaData.getDificultad() == null) {
            tareaData.setDificultad("MEDIA");
        }

        model.addAttribute("usuario", usuario);
        return "formNuevaTarea";
    }

    @PostMapping("/usuarios/{id}/tareas/nueva")
    public String nuevaTarea(@PathVariable(value = "id") Long idUsuario, @ModelAttribute TareaData tareaData,
                             Model model, RedirectAttributes flash,
                             HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);
        try {
            tareaService.nuevaTareaUsuario(idUsuario, tareaData.getTitulo(), tareaData.getPrioridad(), tareaData.getDificultad());
        } catch (TareaServiceException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        flash.addFlashAttribute("mensaje", "Tarea creada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @PostMapping("/usuarios/{id}/tareas/ia")
    public String crearTareaConIA(@PathVariable(value = "id") Long idUsuario,
                                  @RequestParam(value = "prompt", required = false) String prompt,
                                  RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        try {
            TareaData tareaCreada = tareaService.crearTareaConIA(idUsuario, prompt);
            flash.addFlashAttribute("mensaje", "Tarea generada con IA: \"" + tareaCreada.getTitulo() + "\"");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value = "id") Long idUsuario,
                                @RequestParam(value = "estado", required = false, defaultValue = "todas") String estado,
                                @RequestParam(value = "prioridad", required = false, defaultValue = "TODAS") String prioridad,
                                @RequestParam(value = "dificultad", required = false, defaultValue = "TODAS") String dificultad,
                                @RequestParam(value = "etiqueta", required = false, defaultValue = "TODAS") String etiqueta,
                                @RequestParam(value = "orden", required = false, defaultValue = "RECIENTES") String orden,
                                Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);
        String prioridadNormalizada = normalizarPrioridad(prioridad);
        String dificultadNormalizada = normalizarDificultad(dificultad);
        String etiquetaNormalizada = normalizarEtiqueta(etiqueta, idUsuario);
        Long idEtiqueta = "TODAS".equals(etiquetaNormalizada) ? null : Long.valueOf(etiquetaNormalizada);
        String ordenNormalizado = normalizarOrden(orden);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                idUsuario, estado, prioridadNormalizada, dificultadNormalizada, idEtiqueta, ordenNormalizado);

        List<TareaData> tareasPorHacer = tareas.stream()
                .filter(t -> !t.isCompletada() && (t.getProgreso() == null || t.getProgreso() == 0))
                .collect(Collectors.toList());

        List<TareaData> tareasEnCurso = tareas.stream()
                .filter(t -> !t.isCompletada() && t.getProgreso() != null && t.getProgreso() > 0 && t.getProgreso() < 100)
                .collect(Collectors.toList());

        List<TareaData> tareasHechas = tareas.stream()
                .filter(TareaData::isCompletada)
                .collect(Collectors.toList());

        List<TareaData> tareasMismosFiltros = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                idUsuario, "todas", prioridadNormalizada, dificultadNormalizada, idEtiqueta, ordenNormalizado);
        long numCompletadas = tareasMismosFiltros.stream().filter(TareaData::isCompletada).count();
        long numPendientes = tareasMismosFiltros.size() - numCompletadas;
        int puntosEsfuerzoPendientes = tareasMismosFiltros.stream()
                .filter(t -> !t.isCompletada())
                .mapToInt(TareaData::getPuntosEsfuerzo)
                .sum();

        boolean hayFiltrosActivos = !"todas".equalsIgnoreCase(estado)
                || !"TODAS".equals(prioridadNormalizada)
                || !"TODAS".equals(dificultadNormalizada)
                || idEtiqueta != null
                || !"RECIENTES".equals(ordenNormalizado);

        List<TareaData> tareasPapelera = tareaService.listarTareasPapelera(idUsuario);
        model.addAttribute("tareasPapelera", tareasPapelera);
        model.addAttribute("usuario", usuario);
        model.addAttribute("tareas", tareas);
        model.addAttribute("tareasPorHacer", tareasPorHacer);
        model.addAttribute("tareasEnCurso", tareasEnCurso);
        model.addAttribute("tareasHechas", tareasHechas);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridadNormalizada);
        model.addAttribute("dificultadSeleccionada", dificultadNormalizada);
        model.addAttribute("etiquetaSeleccionada", etiquetaNormalizada);
        model.addAttribute("etiquetasUsuario", etiquetaService.allEtiquetasUsuario(idUsuario));
        model.addAttribute("ordenSeleccionado", ordenNormalizado);
        model.addAttribute("numPendientes", numPendientes);
        model.addAttribute("numCompletadas", numCompletadas);
        model.addAttribute("numTodas", tareasMismosFiltros.size());
        model.addAttribute("puntosEsfuerzoPendientes", puntosEsfuerzoPendientes);
        model.addAttribute("hayFiltrosActivos", hayFiltrosActivos);
        model.addAttribute("numPapelera", tareaService.listarTareasPapelera(idUsuario).size());
        return "listaTareas";
    }

    @GetMapping("/tareas/{id}/editar")
    public String formEditaTarea(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
                                 Model model, HttpSession session) {

        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        model.addAttribute("usuario", usuarioService.findById(tarea.getUsuarioId()));
        model.addAttribute("tarea", tarea);
        model.addAttribute("etiquetasUsuario", etiquetaService.allEtiquetasUsuario(tarea.getUsuarioId()));
        model.addAttribute("idsEtiquetasTarea", tarea.getEtiquetas().stream()
                .map(EtiquetaData::getId).collect(Collectors.toSet()));
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad());
        tareaData.setDificultad(tarea.getDificultad() != null ? tarea.getDificultad() : "MEDIA");
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
                                       @RequestParam(value = "idsEtiquetas", required = false) List<Long> idsEtiquetas,
                                       Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();
        comprobarUsuarioLogeado(idUsuario);

        try {
            tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad(), tareaData.getDificultad(), idsEtiquetas);
        } catch (EtiquetaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/usuarios/" + idUsuario + "/tareas";
        } catch (TareaServiceException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        flash.addFlashAttribute("mensaje", "Tarea modificada correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseBody
    public String borrarTarea(@PathVariable(value = "id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        tareaService.moverAPapelera(idTarea);
        return "";
    }

    @GetMapping("/usuarios/{id}/papelera")
    public String papeleraTareas(@PathVariable("id") Long idUsuario, Model model) {
        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }

        List<TareaData> tareasPapelera = tareaService.listarTareasPapelera(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("tareasPapelera", tareasPapelera);
        return "papeleraTareas";
    }

    @PostMapping("/tareas/{id}/restaurar")
    public String restaurarTarea(@PathVariable("id") Long idTarea,
                                 RedirectAttributes flash) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();
        comprobarUsuarioLogeado(idUsuario);

        tareaService.restaurarTarea(idTarea);
        flash.addFlashAttribute("mensaje", "Tarea restaurada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/papelera";
    }

    @PostMapping("/usuarios/{id}/papelera/vaciar")
    public String vaciarPapelera(@PathVariable("id") Long idUsuario,
                                 RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);

        tareaService.vaciarPapelera(idUsuario);
        flash.addFlashAttribute("mensaje", "Papelera vaciada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/papelera";
    }

    @PostMapping("/tareas/{id}/completar")
    public String cambiarEstadoTarea(@PathVariable(value = "id") Long idTarea,
                                     @RequestParam(value = "estado", required = false, defaultValue = "todas") String estado,
                                     @RequestParam(value = "prioridad", required = false, defaultValue = "TODAS") String prioridad,
                                     @RequestParam(value = "dificultad", required = false, defaultValue = "TODAS") String dificultad,
                                     @RequestParam(value = "etiqueta", required = false, defaultValue = "TODAS") String etiqueta,
                                     @RequestParam(value = "orden", required = false, defaultValue = "RECIENTES") String orden,
                                     RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();
        comprobarUsuarioLogeado(idUsuario);

        tareaService.cambiarEstadoCompletada(idTarea);
        flash.addFlashAttribute("mensaje", "Estado de la tarea actualizado");

        String prioridadNormalizada = normalizarPrioridad(prioridad);
        String dificultadNormalizada = normalizarDificultad(dificultad);
        String ordenNormalizado = normalizarOrden(orden);

        return "redirect:" + construirUrlListado(idUsuario, estado, prioridadNormalizada, dificultadNormalizada, normalizarEtiqueta(etiqueta, idUsuario), ordenNormalizado);
    }

    @PostMapping("/tareas/{id}/estado-kanban")
    @ResponseBody
    public ResponseEntity<?> moverTarjetaKanban(@PathVariable("id") Long idTarea,
                                                @RequestParam("columna") String columna) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        String columnaNorm = (columna == null) ? "" : columna.trim().toUpperCase();
        int nuevoProgreso;
        if ("PENDIENTES".equals(columnaNorm)) {
            if (tarea.isCompletada() && tarea.getSubtareas() != null) {
                for (SubtareaData sub : tarea.getSubtareas()) {
                    if (sub.isCompletada()) {
                        tareaService.alternarSubtarea(sub.getId());
                    }
                }
            }
            nuevoProgreso = 0;
        } else if ("EN_CURSO".equals(columnaNorm)) {
            if (tarea.isCompletada()) {
                if (tarea.getSubtareas() != null) {
                    for (SubtareaData sub : tarea.getSubtareas()) {
                        if (sub.isCompletada()) {
                            tareaService.alternarSubtarea(sub.getId());
                        }
                    }
                }
                nuevoProgreso = 0;
            } else {
                int actual = (tarea.getProgreso() != null) ? tarea.getProgreso() : 0;
                nuevoProgreso = (actual < 100) ? actual : 0;
            }
        } else if ("HECHAS".equals(columnaNorm)) {
            nuevoProgreso = 100;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Columna Kanban no válida: " + columna);
        }

        TareaData actualizada = tareaService.actualizarProgreso(idTarea, nuevoProgreso);
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("id", actualizada.getId());
        respuesta.put("progreso", actualizada.getProgreso());
        respuesta.put("colorProgreso", actualizada.getColorProgreso());
        respuesta.put("completada", actualizada.isCompletada());
        respuesta.put("vencida", actualizada.isVencida());
        respuesta.put("puntosEsfuerzo", actualizada.getPuntosEsfuerzo());
        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/tareas/{id}/progreso")
    public String actualizarProgreso(@PathVariable("id") Long idTarea,
                                     @RequestParam("progreso") Integer progreso,
                                     RedirectAttributes flash) {
        Long idUsuario = managerUserSession.usuarioLogeado();
        if (idUsuario == null) {
            throw new UsuarioNoLogeadoException();
        }

        TareaData tarea = tareaService.findById(idTarea);
        if (tarea != null) {
            comprobarUsuarioLogeado(tarea.getUsuarioId());
        }

        try {
            tareaService.actualizarProgreso(idTarea, progreso);
            flash.addFlashAttribute("mensaje", "Progreso actualizado correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @PostMapping("/tareas/{id}/subtareas")
    public String crearSubtarea(@PathVariable("id") Long idTarea,
                                @RequestParam("titulo") String titulo,
                                RedirectAttributes flash) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        try {
            tareaService.crearSubtarea(idTarea, titulo);
            flash.addFlashAttribute("mensaje", "Subtarea creada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/subtareas/{id}/completar")
    public String alternarSubtarea(@PathVariable("id") Long idSubtarea,
                                   RedirectAttributes flash) {
        SubtareaData subtarea = tareaService.findSubtareaById(idSubtarea);
        if (subtarea == null) {
            throw new TareaNotFoundException();
        }
        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        tareaService.alternarSubtarea(idSubtarea);
        flash.addFlashAttribute("mensaje", "Estado de la subtarea actualizado");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/subtareas/{id}/editar")
    public String editarSubtarea(@PathVariable("id") Long idSubtarea,
                                 @RequestParam("titulo") String titulo,
                                 RedirectAttributes flash) {
        SubtareaData subtarea = tareaService.findSubtareaById(idSubtarea);
        if (subtarea == null) {
            throw new TareaNotFoundException();
        }
        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        try {
            tareaService.modificarSubtarea(idSubtarea, titulo);
            flash.addFlashAttribute("mensaje", "Subtarea modificada correctamente");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @PostMapping("/subtareas/{id}/borrar")
    public String borrarSubtarea(@PathVariable("id") Long idSubtarea,
                                 RedirectAttributes flash) {
        SubtareaData subtarea = tareaService.findSubtareaById(idSubtarea);
        if (subtarea == null) {
            throw new TareaNotFoundException();
        }
        TareaData tarea = tareaService.findById(subtarea.getTareaId());
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        Long idUsuario = tareaService.borrarSubtarea(idSubtarea);
        flash.addFlashAttribute("mensaje", "Subtarea eliminada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }

    @GetMapping("/usuarios/{id}/tareas/calendario")
    public String calendarioTareas(@PathVariable("id") Long idUsuario,
                                   @RequestParam(value = "mes", required = false) String mesParam,
                                   Model model) {
        Long idLogeado = managerUserSession.usuarioLogeado();
        if (idLogeado == null) {
            throw new UsuarioNoLogeadoException();
        }
        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }

        YearMonth mesActual;
        try {
            mesActual = (mesParam == null || mesParam.trim().isEmpty())
                    ? YearMonth.now()
                    : YearMonth.parse(mesParam.trim());
        } catch (DateTimeParseException e) {
            mesActual = YearMonth.now();
        }

        List<TareaData> tareas = tareaService.allTareasUsuario(idUsuario);

        LocalDate primerDiaMes = mesActual.atDay(1);
        int desplazamientoLunes = primerDiaMes.getDayOfWeek().getValue() - 1;
        LocalDate fechaCelda = primerDiaMes.minusDays(desplazamientoLunes);

        List semanas = new ArrayList<>();
        for (int s = 0; s < 6; s++) {
            List semana = new ArrayList<>();
            boolean hayDiaDelMesEnSemana = false;
            for (int d = 0; d < 7; d++) {
                LocalDate diaActual = fechaCelda;
                boolean enMes = diaActual.getMonth().equals(mesActual.getMonth())
                        && diaActual.getYear() == mesActual.getYear();
                if (enMes) {
                    hayDiaDelMesEnSemana = true;
                }

                List<TareaData> tareasDia = tareas.stream()
                        .filter(t -> estaEnDia(t, diaActual))
                        .collect(Collectors.toList());

                Map<String, Object> celda = new HashMap<>();
                celda.put("fecha", diaActual);
                celda.put("enMes", enMes);
                celda.put("tareas", tareasDia);
                semana.add(celda);

                fechaCelda = fechaCelda.plusDays(1);
            }
            if (hayDiaDelMesEnSemana || s < 4) {
                semanas.add(semana);
            }
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("mesActual", mesActual);
        model.addAttribute("mesAnterior", mesActual.minusMonths(1).toString());
        model.addAttribute("mesSiguiente", mesActual.plusMonths(1).toString());
        model.addAttribute("semanas", semanas);
        model.addAttribute("tareas", tareas);
        return "calendarioTareas";
    }

    private boolean estaEnDia(TareaData tarea, LocalDate dia) {
        LocalDate inicio = tarea.getFechaInicio();
        LocalDate fin = tarea.getFechaFin();
        if (inicio == null && fin == null) {
            return false;
        }
        if (inicio != null && fin != null) {
            return !dia.isBefore(inicio) && !dia.isAfter(fin);
        }
        if (inicio != null) {
            return dia.equals(inicio);
        }
        return dia.equals(fin);
    }

    @PostMapping("/tareas/{id}/fechas")
    public String actualizarFechas(@PathVariable("id") Long idTarea,
                                   @RequestParam(value = "fechaFin", required = false) String fechaFinStr,
                                   RedirectAttributes flash) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }
        comprobarUsuarioLogeado(tarea.getUsuarioId());

        try {
            LocalDate fin = (fechaFinStr == null || fechaFinStr.trim().isEmpty())
                    ? null : LocalDate.parse(fechaFinStr.trim());
            tareaService.actualizarFechaFinTarea(idTarea, fin);
            flash.addFlashAttribute("mensaje", "Fecha prevista de finalización actualizada");
        } catch (DateTimeParseException e) {
            flash.addFlashAttribute("error", "Formato de fecha no válido");
        } catch (TareaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas/calendario";
    }

    @GetMapping("/usuarios/{id}/tareas/estadisticas")
    public String estadisticasTareas(@PathVariable("id") Long idUsuario, Model model) {
        Long idLogeado = managerUserSession.usuarioLogeado();
        if (idLogeado == null) {
            throw new UsuarioNoLogeadoException();
        }
        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }

        EstadisticasTareaData estadisticas = tareaService.obtenerEstadisticasUsuario(idUsuario);
        model.addAttribute("usuario", usuario);
        model.addAttribute("estadisticas", estadisticas);
        return "estadisticasTareas";
    }

    @PostMapping("/usuarios/{id}/tareas/configurar-ia")
    public String configurarApiKeyIA(@PathVariable("id") Long idUsuario,
                                     @RequestParam(value = "apiKey", required = false) String apiKey,
                                     RedirectAttributes flash) {
        comprobarUsuarioLogeado(idUsuario);
        String claveLimpia = (apiKey == null) ? "" : apiKey.trim();

        try {
            generadorTareasIAService.configurarApiKey(claveLimpia);

            if (claveLimpia.isEmpty()) {
                flash.addFlashAttribute("mensaje", "API key vacía: se usará el analizador local de respaldo");
            } else {
                flash.addFlashAttribute("mensaje", "API key guardada en .env y activada");
            }
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/usuarios/" + idUsuario + "/tareas";
    }


}