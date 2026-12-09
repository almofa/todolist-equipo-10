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
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        Etiqueta etiqueta = new Etiqueta(usuario, nombre, color);
        etiquetaRepository.save(etiqueta);
        return modelMapper.map(etiqueta, EtiquetaData.class);
    }
}
