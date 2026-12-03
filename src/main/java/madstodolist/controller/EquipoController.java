package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.EquipoControllerException;
import madstodolist.controller.exception.UnauthorizedException;
import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EquipoService;
import madstodolist.service.EquipoServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.List;

@Controller
public class EquipoController {

    @Autowired
    private EquipoService equipoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ManagerUserSession managerUserSession;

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
            model.addAttribute("usuarios", equipoService.usuariosEquipo(idEquipo));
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
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();

        try {
            if (descripcion != null) {
                equipoService.crearEquipo(nombre, descripcion, idUsuario);
            } else {
                equipoService.crearEquipo(nombre, null, idUsuario);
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
}