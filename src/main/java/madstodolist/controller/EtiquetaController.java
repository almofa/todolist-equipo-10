package madstodolist.controller;

import madstodolist.authentication.ManagerUserSession;
import madstodolist.controller.exception.EtiquetaNotFoundException;
import madstodolist.dto.EtiquetaData;
import madstodolist.dto.UsuarioData;
import madstodolist.service.EtiquetaService;
import madstodolist.service.EtiquetaServiceException;
import madstodolist.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EtiquetaController {

    @Autowired
    private EtiquetaService etiquetaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ManagerUserSession managerUserSession;

    @GetMapping("/etiquetas")
    public String listadoEtiquetas(Model model) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();
        UsuarioData usuario = usuarioService.findById(idUsuario);

        model.addAttribute("usuario", usuario);
        model.addAttribute("etiquetas", etiquetaService.allEtiquetasUsuario(idUsuario));
        return "listaEtiquetas";
    }

    @PostMapping("/etiquetas/nueva")
    public String nuevaEtiqueta(@RequestParam("nombre") String nombre,
                                @RequestParam("color") String color,
                                RedirectAttributes flash) {
        Long idUsuario = managerUserSession.comprobarUsuarioLogeado();

        try {
            etiquetaService.nuevaEtiquetaUsuario(idUsuario, nombre, color);
            flash.addFlashAttribute("mensaje", "Etiqueta creada correctamente");
        } catch (EtiquetaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/etiquetas";
    }

    @PostMapping("/etiquetas/{id}/editar")
    public String editarEtiqueta(@PathVariable("id") Long idEtiqueta,
                                 @RequestParam("nombre") String nombre,
                                 @RequestParam("color") String color,
                                 RedirectAttributes flash) {
        comprobarPropietario(idEtiqueta);

        try {
            etiquetaService.modificaEtiqueta(idEtiqueta, nombre, color);
            flash.addFlashAttribute("mensaje", "Etiqueta modificada correctamente");
        } catch (EtiquetaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/etiquetas";
    }

    @PostMapping("/etiquetas/{id}/borrar")
    public String borrarEtiqueta(@PathVariable("id") Long idEtiqueta, RedirectAttributes flash) {
        comprobarPropietario(idEtiqueta);

        try {
            etiquetaService.borraEtiqueta(idEtiqueta);
            flash.addFlashAttribute("mensaje", "Etiqueta borrada correctamente");
        } catch (EtiquetaServiceException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/etiquetas";
    }

    // Comprueba que la etiqueta existe y que pertenece al usuario logeado
    private void comprobarPropietario(Long idEtiqueta) {
        EtiquetaData etiqueta = etiquetaService.findById(idEtiqueta);
        if (etiqueta == null) {
            throw new EtiquetaNotFoundException();
        }
        managerUserSession.comprobarUsuarioLogeado(etiqueta.getUsuarioId());
    }
}
