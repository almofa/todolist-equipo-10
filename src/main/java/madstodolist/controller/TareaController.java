package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.controller.exception.TareaNotFoundException;
import madstodolist.dto.EstadisticasTareaData;
import madstodolist.dto.SubtareaData;
import madstodolist.dto.TareaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.TareaService;
import madstodolist.service.TareaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import madstodolist.service.TareaServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;
import javax.servlet.http.HttpSession;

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

    private void comprobarUsuarioLogeado(Long idUsuario) {
        Long idUsuarioLogeado = managerUserSession.usuarioLogeado();
        if (!idUsuario.equals(idUsuarioLogeado))
            throw new UsuarioNoLogeadoException();
    }

    private String normalizarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.trim().isEmpty()) {
            return "TODAS";
        }
        String normalizada = prioridad.trim().toUpperCase();
        return PRIORIDADES_FILTRO_VALIDAS.contains(normalizada) ? normalizada : "TODAS";
    }

    @GetMapping("/usuarios/{id}/tareas/nueva")
    public String formNuevaTarea(@PathVariable(value="id") Long idUsuario,
                                 @ModelAttribute TareaData tareaData, Model model,
                                 HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);

        UsuarioData usuario = usuarioService.findById(idUsuario);

        if (tareaData.getPrioridad() == null) {
            tareaData.setPrioridad("MEDIA");
        }

        model.addAttribute("usuario", usuario);
        return "formNuevaTarea";
    }

    @PostMapping("/usuarios/{id}/tareas/nueva")
    public String nuevaTarea(@PathVariable(value="id") Long idUsuario, @ModelAttribute TareaData tareaData,
                             Model model, RedirectAttributes flash,
                             HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);
        try {
            tareaService.nuevaTareaUsuario(idUsuario, tareaData.getTitulo(), tareaData.getPrioridad());
        }catch (TareaServiceException e){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        flash.addFlashAttribute("mensaje", "Tarea creada correctamente");
        return "redirect:/usuarios/" + idUsuario + "/tareas";
     }

    @GetMapping("/usuarios/{id}/tareas")
    public String listadoTareas(@PathVariable(value="id") Long idUsuario,
                                @RequestParam(value="estado", required=false, defaultValue="todas") String estado,
                                @RequestParam(value="prioridad", required=false, defaultValue="TODAS") String prioridad,
                                Model model, HttpSession session) {

        comprobarUsuarioLogeado(idUsuario);
        String prioridadNormalizada = normalizarPrioridad(prioridad);

        UsuarioData usuario = usuarioService.findById(idUsuario);
        List<TareaData> tareas = tareaService.allTareasUsuarioPorEstadoYPrioridad(idUsuario, estado, prioridadNormalizada);
        model.addAttribute("usuario", usuario);
        model.addAttribute("tareas", tareas);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridadNormalizada);
        // Contadores para mostrar en las pestañas de filtrado
        List<TareaData> tareasMismaPrioridad = tareaService.allTareasUsuarioPorEstadoYPrioridad(idUsuario, "todas", prioridadNormalizada);
        long numCompletadas = tareasMismaPrioridad.stream().filter(TareaData::isCompletada).count();
        long numPendientes = tareasMismaPrioridad.size() - numCompletadas;
        model.addAttribute("numPendientes", numPendientes);
        model.addAttribute("numCompletadas", numCompletadas);
        model.addAttribute("numTodas", tareasMismaPrioridad.size());
        return "listaTareas";
    }

    @GetMapping("/tareas/{id}/editar")
    public String formEditaTarea(@PathVariable(value="id") Long idTarea, @ModelAttribute TareaData tareaData,
                                 Model model, HttpSession session) {

        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        model.addAttribute("tarea", tarea);
        tareaData.setTitulo(tarea.getTitulo());
        tareaData.setPrioridad(tarea.getPrioridad());
        return "formEditarTarea";
    }

    @PostMapping("/tareas/{id}/editar")
    public String grabaTareaModificada(@PathVariable(value="id") Long idTarea, @ModelAttribute TareaData tareaData,
                                       Model model, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        Long idUsuario = tarea.getUsuarioId();

        comprobarUsuarioLogeado(idUsuario);

        try {
            tareaService.modificaTarea(idTarea, tareaData.getTitulo(), tareaData.getPrioridad());
        } catch (TareaServiceException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        flash.addFlashAttribute("mensaje", "Tarea modificada correctamente");
        return "redirect:/usuarios/" + tarea.getUsuarioId() + "/tareas";
    }

    @DeleteMapping("/tareas/{id}")
    @ResponseBody
    // La anotación @ResponseBody sirve para que la cadena devuelta sea la resupuesta
    // de la petición HTTP, en lugar de una plantilla thymeleaf
    public String borrarTarea(@PathVariable(value="id") Long idTarea, RedirectAttributes flash, HttpSession session) {
        TareaData tarea = tareaService.findById(idTarea);
        if (tarea == null) {
            throw new TareaNotFoundException();
        }

        comprobarUsuarioLogeado(tarea.getUsuarioId());

        tareaService.borraTarea(idTarea);
        return "";
    }

    @PostMapping("/tareas/{id}/completar")
    public String cambiarEstadoTarea(@PathVariable(value="id") Long idTarea,
                                     @RequestParam(value="estado", required=false, defaultValue="todas") String estado,
                                     @RequestParam(value="prioridad", required=false, defaultValue="TODAS") String prioridad,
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
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromPath("/usuarios/{id}/tareas")
                .queryParam("estado", estado);
        if (!"TODAS".equals(prioridadNormalizada)) {
            uriBuilder.queryParam("prioridad", prioridadNormalizada);
        }
        String redirectUrl = uriBuilder.buildAndExpand(idUsuario).encode().toUriString();
        return "redirect:" + redirectUrl;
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

        // Construimos las semanas del mes (lunes a domingo) con las tareas de cada día
        LocalDate primerDiaMes = mesActual.atDay(1);
        int desplazamientoLunes = primerDiaMes.getDayOfWeek().getValue() - 1; // 0 = lunes
        LocalDate fechaCelda = primerDiaMes.minusDays(desplazamientoLunes);

        List<List<Map<String, Object>>> semanas = new ArrayList<>();
        for (int s = 0; s < 6; s++) {
            List<Map<String, Object>> semana = new ArrayList<>();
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
}

