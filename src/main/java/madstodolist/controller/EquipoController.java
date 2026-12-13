package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.EquipoControllerException;
import madstodolist.controller.exception.UnauthorizedException;
import madstodolist.controller.exception.UsuarioNoLogeadoException;
import madstodolist.dto.ActividadEquipoData;
import madstodolist.dto.EquipoData;
import madstodolist.dto.TareaEquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import madstodolist.service.TareaEquipoService;
import madstodolist.service.TareaEquipoServiceException;
import madstodolist.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.Map;

@Controller
public class EquipoController {

    private static final Logger logger = LoggerFactory.getLogger(EquipoController.class);

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ManagerUserSession managerUserSession;

    @Autowired
    private TareaEquipoService tareaEquipoService;

    @GetMapping("/equipos")
    public String listadoEquipos(Model model, HttpSession session) {
        Long idUsuarioLogeado = managerUserSession.comprobarUsuarioLogeado();
        UsuarioData usuario = usuarioService.findById(idUsuarioLogeado);
        List<EquipoData> equipos = equipoService.findAllOrdenadoPorNombre();

        model.addAttribute("usuario", usuario);
        model.addAttribute("equipos", equipos);
        return "listadoEquipos";
    }

    @GetMapping("/equipos/{id}")
    public String detalleEquipo(@PathVariable("id") Long idEquipo, Model model, RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        UsuarioData usuario = usuarioService.findById(idUsuario);

        try {
            EquipoData equipo = equipoService.recuperarEquipo(idEquipo);
            UsuarioData lider = (equipo.getLiderId() != null) ? usuarioService.findById(equipo.getLiderId()) : null;

            model.addAttribute("usuario", usuario);
            model.addAttribute("equipo", equipo);
            model.addAttribute("lider", lider);
            List<UsuarioData> miembros = equipoService.usuariosEquipo(idEquipo);
            model.addAttribute("usuarios", miembros);

            // Las tareas del equipo solo las ven sus miembros
            boolean esMiembro = miembros.stream().anyMatch(m -> idUsuario.equals(m.getId()));
            model.addAttribute("esMiembro", esMiembro);
            // Solo el líder puede asignar las tareas del equipo (historia 008)
            boolean esLider = idUsuario.equals(equipo.getLiderId());
            model.addAttribute("esLider", esLider);
            // Colaboradores del equipo (historia 017): pueden asignar tareas, igual que el líder
            Set<Long> colaboradoresIds = equipoService.colaboradoresEquipo(idEquipo).stream()
                    .map(UsuarioData::getId).collect(Collectors.toSet());
            model.addAttribute("colaboradoresIds", colaboradoresIds);
            model.addAttribute("puedeAsignar", esLider || colaboradoresIds.contains(idUsuario));
            model.addAttribute("tareasEquipo", esMiembro ? tareasDelEquipo(idEquipo, idUsuario) : Collections.emptyList());
            // Actividad reciente del equipo, también solo para sus miembros (historia 011)
            model.addAttribute("actividadEquipo", esMiembro ? actividadDelEquipo(idEquipo, idUsuario) : Collections.emptyList());
            return "detalleEquipo";
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/equipos";
        }
    }

    @PostMapping("/equipos/nuevo")
    public String crearEquipo(@RequestParam("nombre") String nombre,
                              @RequestParam(value = "descripcion", required = false) String descripcion,
                              RedirectAttributes flash) {
        managerUserSession.comprobarUsuarioLogeado();

        try {
            if (descripcion != null) {
                equipoService.crearEquipo(nombre, descripcion);
            } else {
                equipoService.crearEquipo(nombre);
            }
            flash.addFlashAttribute("mensaje", "Equipo creado correctamente");
        } catch (EquipoServiceException | EquipoControllerException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{id}/apply")
    public String anadirUsuarioAEquipo(@PathVariable("id") Long idEquipo,
                                       RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();

        try {
            equipoService.añadirUsuarioAEquipo(idEquipo, idUsuario);
            flash.addFlashAttribute("mensaje", "Te has unido al equipo correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{id}/exit")
    public String salirDeEquipo(@PathVariable("id") Long idEquipo,
                                RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();

        try {
            equipoService.eliminarUsuarioDeEquipo(idEquipo, idUsuario);
            flash.addFlashAttribute("mensaje", "Has salido del equipo correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @GetMapping("/equipos/{id}/editar")
    public String formEditarEquipo(@PathVariable("id") Long idEquipo,
                                   Model model,
                                   RedirectAttributes flash) {
        managerUserSession.comprobarAdmin();

        try {
            EquipoData equipo = equipoService.recuperarEquipo(idEquipo);
            model.addAttribute("equipo", equipo);
            return "formEditarEquipo";
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/equipos";
        }
    }

    @PostMapping("/equipos/{id}/editar")
    public String editarEquipo(@PathVariable("id") Long idEquipo,
                               @RequestParam("nombre") String nuevoNombre,
                               @RequestParam(value = "descripcion", required = false) String nuevaDescripcion,
                               RedirectAttributes flash) {
        managerUserSession.comprobarAdmin();

        try {
            if (nuevaDescripcion != null) {
                equipoService.modificarEquipo(idEquipo, nuevoNombre, nuevaDescripcion);
            } else {
                equipoService.modificarEquipo(idEquipo, nuevoNombre);
            }
            flash.addFlashAttribute("mensaje", "Equipo modificado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{id}/borrar")
    public String borrarEquipo(@PathVariable("id") Long idEquipo,
                               RedirectAttributes flash) {
        // Lanza UnauthorizedException si no es admin, la cual es capturada por GlobalExceptionHandler
        managerUserSession.comprobarAdmin();

        try {
            equipoService.borrarEquipo(idEquipo);
            flash.addFlashAttribute("mensaje", "Equipo eliminado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/equipos";
    }

    @PostMapping("/equipos/{idEquipo}/transferir-liderazgo")
    public String transferirLiderazgo(@PathVariable("idEquipo") Long idEquipo,
                                      @RequestParam(value = "nuevoLiderId", required = false) Long nuevoLiderId,
                                      RedirectAttributes flash) {
        Long idUsuarioActual = managerUserSession.comprobarUsuarioLogeado();

        if (nuevoLiderId == null) {
            flash.addFlashAttribute("error", "Debes seleccionar un miembro para transferir el liderazgo");
            return "redirect:/equipos/" + idEquipo;
        }

        try {
            equipoService.transferirLiderazgo(idEquipo, nuevoLiderId, idUsuarioActual);
            flash.addFlashAttribute("mensaje", "Liderazgo transferido correctamente");
        } catch (IllegalArgumentException | SecurityException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    @PostMapping("/equipos/{idEquipo}/asignar-lider")
    public String asignarLider(@PathVariable("idEquipo") Long idEquipo,
                               @RequestParam(value = "usuarioId", required = false) Long usuarioId,
                               RedirectAttributes flash) {
        Long idUsuarioSolicitante = managerUserSession.comprobarUsuarioLogeado();
        Long idObjetivo = (usuarioId != null) ? usuarioId : idUsuarioSolicitante;

        try {
            equipoService.asignarLiderInicial(idEquipo, idObjetivo);
            flash.addFlashAttribute("mensaje", "Líder asignado correctamente");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo;
    }

    // ===== Roles en el equipo: colaboradores (historia 017) =====
    // Vuelven a la lista de miembros (#miembros-equipo) con su mensaje en "mensajeMiembros" / "errorMiembros"

    @PostMapping("/equipos/{idEquipo}/colaboradores")
    public String hacerColaborador(@PathVariable("idEquipo") Long idEquipo,
                                   @RequestParam("usuarioId") Long usuarioId,
                                   RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            equipoService.hacerColaborador(idEquipo, idUsuario, usuarioId);
            flash.addFlashAttribute("mensajeMiembros", "Rol de colaborador asignado");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("errorMiembros", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo + "#miembros-equipo";
    }

    @PostMapping("/equipos/{idEquipo}/colaboradores/{usuarioId}/quitar")
    public String quitarColaborador(@PathVariable("idEquipo") Long idEquipo,
                                    @PathVariable("usuarioId") Long usuarioId,
                                    RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            equipoService.quitarColaborador(idEquipo, idUsuario, usuarioId);
            flash.addFlashAttribute("mensajeMiembros", "Rol de colaborador quitado");
        } catch (EquipoServiceException e) {
            flash.addFlashAttribute("errorMiembros", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo + "#miembros-equipo";
    }

    // Las acciones sobre tareas de equipo vuelven a la sección de tareas (#tareas-equipo)
    // y dejan su mensaje en "mensajeTareas" / "errorTareas", que se muestran dentro de esa sección
    // ===== Tareas de equipo (historia 007) =====

    @PostMapping("/equipos/{id}/tareas")
    public String crearTareaEquipo(@PathVariable("id") Long idEquipo,
                                   @RequestParam("titulo") String titulo,
                                   RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            tareaEquipoService.crearTareaEquipo(idEquipo, idUsuario, titulo);
            flash.addFlashAttribute("mensajeTareas", "Tarea añadida al equipo");
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
        }
        return "redirect:/equipos/" + idEquipo + "#tareas-equipo";
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/estado")
    public String cambiarEstadoTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                           @PathVariable("idTarea") Long idTarea,
                                           RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            TareaEquipoData tarea = tareaEquipoService.cambiarEstadoTareaEquipo(idTarea, idUsuario);
            flash.addFlashAttribute("mensajeTareas", tarea.isCompletada() ? "Tarea completada" : "Tarea marcada como pendiente");
            // Volvemos siempre al equipo real de la tarea, aunque la URL indique otro
            return "redirect:/equipos/" + tarea.getEquipoId() + "#tareas-equipo";
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo + "#tareas-equipo";
        }
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/borrar")
    public String borrarTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                    @PathVariable("idTarea") Long idTarea,
                                    RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            Long idEquipoReal = tareaEquipoService.borrarTareaEquipo(idTarea, idUsuario);
            flash.addFlashAttribute("mensajeTareas", "Tarea borrada del equipo");
            // Volvemos siempre al equipo real de la tarea, aunque la URL indique otro
            return "redirect:/equipos/" + idEquipoReal + "#tareas-equipo";
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo + "#tareas-equipo";
        }
    }

    // ===== Asignar tareas de equipo (historia 008) =====

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/asignar")
    public String asignarTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                     @PathVariable("idTarea") Long idTarea,
                                     @RequestParam(value = "usuarioId", required = false) Long idAsignado,
                                     RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        try {
            // usuarioId vacío significa dejar la tarea sin asignar
            TareaEquipoData tarea = tareaEquipoService.asignarTareaEquipo(idTarea, idUsuario, idAsignado);
            flash.addFlashAttribute("mensajeTareas", tarea.getAsignadoNombre() != null
                    ? "Tarea asignada a " + tarea.getAsignadoNombre()
                    : "La tarea ha quedado sin asignar");
            // Volvemos siempre al equipo real de la tarea, aunque la URL indique otro
            return "redirect:/equipos/" + tarea.getEquipoId() + "#tareas-equipo";
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo + "#tareas-equipo";
        }
    }

    // ===== Comentarios en las tareas de equipo (historia 010) =====

    @GetMapping("/equipos/{idEquipo}/tareas/{idTarea}")
    public String detalleTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                     @PathVariable("idTarea") Long idTarea,
                                     Model model, RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        TareaEquipoData tarea;
        try {
            tarea = tareaEquipoService.tareaEquipo(idTarea, idUsuario);
        } catch (TareaEquipoServiceException e) {
            // No es miembro o la tarea no existe: volvemos al equipo con el error arriba
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo;
        }
        // Si la URL indica otro equipo, redirigimos a la URL correcta de la tarea
        if (!tarea.getEquipoId().equals(idEquipo))
            return "redirect:/equipos/" + tarea.getEquipoId() + "/tareas/" + idTarea;
        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        model.addAttribute("tarea", tarea);
        model.addAttribute("comentarios", tareaEquipoService.comentariosTareaEquipo(idTarea, idUsuario));
        return "detalleTareaEquipo";
    }

    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/comentarios")
    public String comentarTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                      @PathVariable("idTarea") Long idTarea,
                                      @RequestParam(value = "texto", required = false) String texto,
                                      RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        TareaEquipoData tarea;
        try {
            // Primero se comprueba que es miembro y que la tarea existe
            tarea = tareaEquipoService.tareaEquipo(idTarea, idUsuario);
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo;
        }
        String detalle = "redirect:/equipos/" + tarea.getEquipoId() + "/tareas/" + idTarea + "#comentarios";
        try {
            tareaEquipoService.comentarTareaEquipo(idTarea, idUsuario, texto);
            flash.addFlashAttribute("mensajeComentario", "Comentario añadido");
        } catch (TareaEquipoServiceException e) {
            // Texto vacío o demasiado largo: se queda en la página de la tarea con el error
            flash.addFlashAttribute("errorComentario", e.getMessage());
        }
        return detalle;
    }

    // ===== Tablero Kanban del equipo (historia 009) =====

    @GetMapping("/equipos/{id}/tablero")
    public String tableroEquipo(@PathVariable("id") Long idEquipo, Model model, RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        List<TareaEquipoData> tareas;
        try {
            // tareasEquipo comprueba que el usuario es miembro del equipo
            tareas = tareaEquipoService.tareasEquipo(idEquipo, idUsuario);
        } catch (TareaEquipoServiceException e) {
            flash.addFlashAttribute("errorTareas", e.getMessage());
            return "redirect:/equipos/" + idEquipo;
        }
        // Repartimos las tareas en las tres columnas del tablero
        Map<String, List<TareaEquipoData>> columnas = new LinkedHashMap<>();
        columnas.put("PENDIENTE", new ArrayList<>());
        columnas.put("EN_CURSO", new ArrayList<>());
        columnas.put("HECHA", new ArrayList<>());
        for (TareaEquipoData tarea : tareas) {
            columnas.computeIfAbsent(tarea.getEstado(), k -> new ArrayList<>()).add(tarea);
        }
        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        model.addAttribute("equipo", equipoService.recuperarEquipo(idEquipo));
        model.addAttribute("columnas", columnas);
        model.addAttribute("totalTareas", tareas.size());
        return "tableroEquipo";
    }

    // Lo llama el JavaScript del tablero al soltar una tarjeta en otra columna
    @PostMapping("/equipos/{idEquipo}/tareas/{idTarea}/mover")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> moverTareaEquipo(@PathVariable("idEquipo") Long idEquipo,
                                                                @PathVariable("idTarea") Long idTarea,
                                                                @RequestParam(value = "columna", required = false) String columna) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        Map<String, Object> respuesta = new HashMap<>();
        try {
            TareaEquipoData tarea = tareaEquipoService.moverTareaEquipo(idTarea, idUsuario, columna);
            respuesta.put("estado", tarea.getEstado());
            respuesta.put("completada", tarea.isCompletada());
            return ResponseEntity.ok(respuesta);
        } catch (TareaEquipoServiceException e) {
            respuesta.put("error", e.getMessage());
            // Columna no válida: 400; no ser miembro o tarea inexistente: 403
            HttpStatus status = e.getMessage().startsWith("Estado no válido") ? HttpStatus.BAD_REQUEST : HttpStatus.FORBIDDEN;
            return ResponseEntity.status(status).body(respuesta);
        }
    }

    @GetMapping("/mis-tareas-equipo")
    public String misTareasEquipo(Model model) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        // Agrupamos por equipo manteniendo el orden del servicio (por nombre de equipo)
        List<TareaEquipoData> asignadas;
        try {
            asignadas = tareaEquipoService.tareasAsignadasUsuario(idUsuario);
        } catch (TareaEquipoServiceException e) {
            // El usuario de la sesión ya no existe: lo tratamos como si no hubiera sesión
            throw new UsuarioNoLogeadoException();
        }
        Map<Long, List<TareaEquipoData>> tareasPorEquipo = new LinkedHashMap<>();
        for (TareaEquipoData tarea : asignadas) {
            tareasPorEquipo.computeIfAbsent(tarea.getEquipoId(), k -> new ArrayList<>()).add(tarea);
        }
        model.addAttribute("usuario", usuarioService.findById(idUsuario));
        model.addAttribute("tareasPorEquipo", tareasPorEquipo);
        return "misTareasEquipo";
    }

    // Si no se puede recuperar la actividad, la página del equipo se muestra igual, sin ella
    private List<ActividadEquipoData> actividadDelEquipo(Long idEquipo, Long idUsuario) {
        try {
            return tareaEquipoService.actividadEquipo(idEquipo, idUsuario);
        } catch (TareaEquipoServiceException e) {
            logger.warn("No se ha podido cargar la actividad del equipo {}: {}", idEquipo, e.getMessage());
            return Collections.emptyList();
        }
    }

    // Si no se pueden recuperar las tareas, la página del equipo se muestra igual, sin ellas
    private List<TareaEquipoData> tareasDelEquipo(Long idEquipo, Long idUsuario) {
        try {
            return tareaEquipoService.tareasEquipo(idEquipo, idUsuario);
        } catch (TareaEquipoServiceException e) {
            logger.warn("No se han podido cargar las tareas del equipo {}: {}", idEquipo, e.getMessage());
            return Collections.emptyList();
        }
    }
}
