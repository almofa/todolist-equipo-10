package madstodolist.service;

import madstodolist.dto.TareaData;
import madstodolist.dto.TareaGeneradaIAData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TareaIAPersistenciaService {

    @Autowired
    private TareaService tareaService;

    @Transactional
    public TareaData persistirTareaGenerada(Long idUsuario, TareaGeneradaIAData generada) {
        TareaData tareaCreada = tareaService.nuevaTareaUsuario(
                idUsuario,
                generada.getTitulo(),
                generada.getPrioridad(),
                generada.getDificultad()
        );

        if (generada.getSubtareas() != null) {
            for (String tituloSubtarea : generada.getSubtareas()) {
                if (tituloSubtarea != null && !tituloSubtarea.trim().isEmpty()) {
                    tareaService.crearSubtarea(tareaCreada.getId(), tituloSubtarea.trim());
                }
            }
        }

        return tareaService.findById(tareaCreada.getId());
    }
}