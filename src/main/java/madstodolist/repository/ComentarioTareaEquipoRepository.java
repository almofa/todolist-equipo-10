package madstodolist.repository;

import madstodolist.model.ComentarioTareaEquipo;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ComentarioTareaEquipoRepository extends CrudRepository<ComentarioTareaEquipo, Long> {
    // Comentarios de una tarea, del más antiguo al más reciente (y por id si tienen la misma fecha)
    List<ComentarioTareaEquipo> findByTareaIdOrderByFechaAscIdAsc(Long tareaId);
}
