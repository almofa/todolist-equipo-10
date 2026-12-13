package madstodolist.service;

import madstodolist.dto.EtiquetaData;
import madstodolist.model.Etiqueta;
import madstodolist.model.Tarea;
import madstodolist.model.Usuario;
import madstodolist.repository.EtiquetaRepository;
import madstodolist.repository.TareaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EtiquetaService {

    Logger logger = LoggerFactory.getLogger(EtiquetaService.class);

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private EtiquetaRepository etiquetaRepository;
    @Autowired
    private TareaRepository tareaRepository;
    @Autowired
    private ModelMapper modelMapper;

    // Color en formato hexadecimal #rrggbb, como el que devuelve <input type="color">
    private static final String PATRON_COLOR = "^#[0-9a-fA-F]{6}$";

    private void comprobarColor(String color) {
        if (color == null || !color.matches(PATRON_COLOR)) {
            throw new EtiquetaServiceException("El color de la etiqueta debe tener el formato #rrggbb");
        }
    }

    @Transactional
    public EtiquetaData nuevaEtiquetaUsuario(Long idUsuario, String nombre, String color) {
        logger.debug("Añadiendo etiqueta " + nombre + " al usuario " + idUsuario);
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new EtiquetaServiceException("El nombre de la etiqueta no puede estar vacío");
        }
        comprobarColor(color);
        if (etiquetaRepository.existsByUsuarioIdAndNombre(idUsuario, nombre)) {
            throw new EtiquetaServiceException("Ya tienes una etiqueta llamada " + nombre);
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null) {
            throw new EtiquetaServiceException("Usuario " + idUsuario + " no existe al crear etiqueta " + nombre);
        }
        Etiqueta etiqueta = new Etiqueta(usuario, nombre, color);
        etiquetaRepository.save(etiqueta);
        return modelMapper.map(etiqueta, EtiquetaData.class);
    }

    @Transactional(readOnly = true)
    public EtiquetaData findById(Long idEtiqueta) {
        logger.debug("Buscando etiqueta " + idEtiqueta);
        Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
        if (etiqueta == null) return null;
        return modelMapper.map(etiqueta, EtiquetaData.class);
    }

    @Transactional
    public EtiquetaData modificaEtiqueta(Long idEtiqueta, String nuevoNombre, String nuevoColor) {
        logger.debug("Modificando etiqueta " + idEtiqueta + " - " + nuevoNombre + " - " + nuevoColor);
        Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
        if (nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            throw new EtiquetaServiceException("El nombre de la etiqueta no puede estar vacío");
        }
        comprobarColor(nuevoColor);
        if (!nuevoNombre.equals(etiqueta.getNombre())
                && etiquetaRepository.existsByUsuarioIdAndNombre(etiqueta.getUsuario().getId(), nuevoNombre)) {
            throw new EtiquetaServiceException("Ya tienes una etiqueta llamada " + nuevoNombre);
        }
        etiqueta.setNombre(nuevoNombre);
        etiqueta.setColor(nuevoColor);
        etiquetaRepository.save(etiqueta);
        return modelMapper.map(etiqueta, EtiquetaData.class);
    }

    @Transactional
    public void borraEtiqueta(Long idEtiqueta) {
        logger.debug("Borrando etiqueta " + idEtiqueta);
        Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
        if (etiqueta == null) {
            throw new EtiquetaServiceException("No existe etiqueta con id " + idEtiqueta);
        }
        // Antes de borrarla se quita de todas sus tareas (tabla intermedia tarea_etiqueta)
        for (Tarea tarea : new ArrayList<>(etiqueta.getTareas())) {
            tarea.removeEtiqueta(etiqueta);
        }
        etiquetaRepository.delete(etiqueta);
    }

    @Transactional(readOnly = true)
    public List<EtiquetaData> allEtiquetasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las etiquetas del usuario " + idUsuario);
        return etiquetaRepository.findByUsuarioIdOrderByNombreAsc(idUsuario).stream()
                .map(etiqueta -> modelMapper.map(etiqueta, EtiquetaData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public void asignarEtiquetaATarea(Long idTarea, Long idEtiqueta) {
        logger.debug("Asignando etiqueta " + idEtiqueta + " a la tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new EtiquetaServiceException("No existe tarea con id " + idTarea);
        }
        Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
        if (etiqueta == null) {
            throw new EtiquetaServiceException("No existe etiqueta con id " + idEtiqueta);
        }
        if (!etiqueta.getUsuario().getId().equals(tarea.getUsuario().getId())) {
            throw new EtiquetaServiceException("La etiqueta " + idEtiqueta + " no pertenece al usuario de la tarea " + idTarea);
        }
        tarea.addEtiqueta(etiqueta);
        tareaRepository.save(tarea);
    }

    @Transactional
    public void quitarEtiquetaDeTarea(Long idTarea, Long idEtiqueta) {
        logger.debug("Quitando etiqueta " + idEtiqueta + " de la tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new EtiquetaServiceException("No existe tarea con id " + idTarea);
        }
        Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
        if (etiqueta == null) {
            throw new EtiquetaServiceException("No existe etiqueta con id " + idEtiqueta);
        }
        tarea.removeEtiqueta(etiqueta);
        tareaRepository.save(tarea);
    }

    @Transactional(readOnly = true)
    public List<EtiquetaData> etiquetasDeTarea(Long idTarea) {
        logger.debug("Devolviendo las etiquetas de la tarea " + idTarea);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new EtiquetaServiceException("No existe tarea con id " + idTarea);
        }
        return tarea.getEtiquetas().stream()
                .sorted(Comparator.comparing(Etiqueta::getNombre))
                .map(etiqueta -> modelMapper.map(etiqueta, EtiquetaData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public void actualizarEtiquetasTarea(Long idTarea, List<Long> idsEtiquetas) {
        logger.debug("Actualizando las etiquetas de la tarea " + idTarea + ": " + idsEtiquetas);
        Tarea tarea = tareaRepository.findById(idTarea).orElse(null);
        if (tarea == null) {
            throw new EtiquetaServiceException("No existe tarea con id " + idTarea);
        }
        // Primero se comprueban todas las etiquetas, para no dejar la tarea a medias si alguna falla
        List<Etiqueta> nuevas = new ArrayList<>();
        if (idsEtiquetas != null) {
            for (Long idEtiqueta : idsEtiquetas) {
                Etiqueta etiqueta = etiquetaRepository.findById(idEtiqueta).orElse(null);
                if (etiqueta == null) {
                    throw new EtiquetaServiceException("No existe etiqueta con id " + idEtiqueta);
                }
                if (!etiqueta.getUsuario().getId().equals(tarea.getUsuario().getId())) {
                    throw new EtiquetaServiceException("La etiqueta " + idEtiqueta + " no pertenece al usuario de la tarea " + idTarea);
                }
                nuevas.add(etiqueta);
            }
        }
        for (Etiqueta etiqueta : new ArrayList<>(tarea.getEtiquetas())) {
            tarea.removeEtiqueta(etiqueta);
        }
        nuevas.forEach(tarea::addEtiqueta);
        tareaRepository.save(tarea);
    }
}
