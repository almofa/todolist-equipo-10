package madstodolist.service;

import madstodolist.dto.EtiquetaData;
import madstodolist.model.Etiqueta;
import madstodolist.model.Usuario;
import madstodolist.repository.EtiquetaRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private ModelMapper modelMapper;

    @Transactional
    public EtiquetaData nuevaEtiquetaUsuario(Long idUsuario, String nombre, String color) {
        logger.debug("Añadiendo etiqueta " + nombre + " al usuario " + idUsuario);
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new EtiquetaServiceException("El nombre de la etiqueta no puede estar vacío");
        }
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
        etiquetaRepository.delete(etiqueta);
    }

    @Transactional(readOnly = true)
    public List<EtiquetaData> allEtiquetasUsuario(Long idUsuario) {
        logger.debug("Devolviendo todas las etiquetas del usuario " + idUsuario);
        return etiquetaRepository.findByUsuarioIdOrderByNombreAsc(idUsuario).stream()
                .map(etiqueta -> modelMapper.map(etiqueta, EtiquetaData.class))
                .collect(Collectors.toList());
    }
}
