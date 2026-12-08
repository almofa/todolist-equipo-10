package madstodolist.service;

import madstodolist.dto.TareaEquipoData;
import madstodolist.model.Equipo;
import madstodolist.model.TareaEquipo;
import madstodolist.model.Usuario;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.TareaEquipoRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TareaEquipoService {

    @Autowired
    private TareaEquipoRepository tareaEquipoRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional
    public TareaEquipoData crearTareaEquipo(Long idEquipo, Long idUsuario, String titulo) {
        Equipo equipo = equipoRepository.findById(idEquipo).orElse(null);
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        TareaEquipo tarea = new TareaEquipo(equipo, usuario, titulo);
        tareaEquipoRepository.save(tarea);
        return mapear(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaEquipoData> tareasEquipo(Long idEquipo, Long idUsuario) {
        return tareaEquipoRepository.findByEquipoIdOrderByIdAsc(idEquipo).stream()
                .map(this::mapear)
                .collect(Collectors.toList());
    }

    // Convierte la entidad en el DTO que se pasa a la vista
    private TareaEquipoData mapear(TareaEquipo tarea) {
        TareaEquipoData data = new TareaEquipoData();
        data.setId(tarea.getId());
        data.setTitulo(tarea.getTitulo());
        data.setCompletada(tarea.isCompletada());
        data.setEquipoId(tarea.getEquipo().getId());
        data.setCreadorId(tarea.getCreador().getId());
        String nombre = tarea.getCreador().getNombre();
        data.setCreadorNombre(nombre != null ? nombre : tarea.getCreador().getEmail());
        return data;
    }
}
