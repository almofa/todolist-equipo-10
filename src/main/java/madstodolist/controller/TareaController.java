package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class TareaController {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    TareaService tareaService;

    @Autowired
    ManagerUserSession managerUserSession;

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

    private String normalizarOrden(String orden) {
        if (orden == null || orden.trim().isEmpty()) {
            return "RECIENTES";
        }
        String normalizada = orden.trim().toUpperCase();
        return ORDENES_VALIDOS.contains(normalizada) ? normalizada : "RECIENTES";
    }

    private String construirUrlListado(Long idUsuario, String estado, String prioridad, String dificultad, String orden) {
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromPath("/usuarios/{id}/tareas")
                .queryParam("estado", (estado == null || estado.trim().isEmpty()) ? "todas" : estado);
        if (!"TODAS".equals(prioridad)) {
            uriBuilder.queryParam("prioridad", prioridad);
        }
        if (!"TODAS".equals(dificultad)) {
            uriBuilder.queryParam("dificultad", dificultad);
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

    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value = "id") Long idUsuario,
                                @RequestParam(value = "estado", required = false, defaultValue = "todas") String estado,
                                @RequestParam(value = "prioridad", required = false, defaultValue = "TODAS") String prioridad,
                                @RequestParam(value = "dificultad", required = false, defaultValue = "TODAS") String dificultad,
                                @RequestParam(value = "orden", required = false, defaultValue = "RECIENTES") String orden,
                                Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);
        String prioridadNormalizada = normalizarPrioridad(prioridad);
        String dificultadNormalizada = normalizarDificultad(dificultad);
        String ordenNormalizado = normalizarOrden(orden);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioFiltradasYOrdenadas(
                idUsuario, estado, prioridadNormalizada, dificultadNormalizada, ordenNormalizado);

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
                idUsuario, "todas", prioridadNormalizada, dificultadNormalizada, ordenNormalizado);
        long numCompletadas = tareasMismosFiltros.stream().filter(TareaData::isCompletada).count();
        long numPendientes = tareasMismosFiltros.size() - numCompletadas;
        int puntosEsfuerzoPendientes = tareasMismosFiltros.stream()
                .filter(t -> !t.isCompletada())
                .mapToInt(TareaData::getPuntosEsfuerzo)
                .sum();

        boolean hayFiltrosActivos = !"todas".equalsIgnoreCase(estado)
                || !"TODAS".equals(prioridadNormalizada)
                || !"TODAS".equals(dificultadNormalizada)
                || !"RECIENTES".equals(ordenNormalizado);

        model.addAttribute("usuario", usuario);
        model.addAttribute("tareas", tareas);
        model.addAttribute("tareasPorHacer", tareasPorHacer);
        model.addAttribute("tareasEnCurso", tareasEnCurso);
        model.addAttribute("tareasHechas", tareasHechas);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridadNormalizada);
        model.addAttribute("dificultadSeleccionada", dificultadNormalizada);
        model.addAttribute("ordenSeleccionado", ordenNormalizado);
        model.addAttribute("numPendientes", numPendientes);
        model.addAttribute("numCompletadas", numCompletadas);
        model.addAttribute("numTodas", tareasMismosFiltros.size());
        model.addAttribute("puntosEsfuerzoPendientes", puntosEsfuerzoPendientes);
        model.addAttribute("hayFiltrosActivos", hayFiltrosActivos);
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

        model.addAttribute("tarea", tarea);
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad());
        tareaData.setDificultad(tarea.getDificultad() != null ? tarea.getDificultad() : "MEDIA");
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value = "id") Long idTarea, @ModelAttribute TareaData tareaData,
                                       Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();
        comprobarUsuarioLogeado(idUsuario);

        try {
            tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad(), tareaData.getDificultad());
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

        tareaService.borraTarea(idTarea);
        return "";
    }

    @PostMapping("/tareas/{id}/completar")
    public String cambiarEstadoTarea(@PathVariable(value = "id") Long idTarea,
                                     @RequestParam(value = "estado", required = false, defaultValue = "todas") String estado,
                                     @RequestParam(value = "prioridad", required = false, defaultValue = "TODAS") String prioridad,
                                     @RequestParam(value = "dificultad", required = false, defaultValue = "TODAS") String dificultad,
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

        return "redirect:" + construirUrlListado(idUsuario, estado, prioridadNormalizada, dificultadNormalizada, ordenNormalizado);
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
            nuevoProgreso = 0;
        } else if ("EN_CURSO".equals(columnaNorm)) {
            int actual = (tarea.getProgreso() != null) ? tarea.getProgreso() : 0;
            nuevoProgreso = (actual > 0 && actual < 100) ? actual : 50;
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
}