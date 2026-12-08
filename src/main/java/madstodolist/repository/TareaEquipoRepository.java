package madstodolist.repository;

import madstodolist.model.TareaEquipo;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface TareaEquipoRepository extends CrudRepository<TareaEquipo, Long> {
    // Tareas de un equipo en orden de creación
    List<TareaEquipo> findByEquipoIdOrderByIdAsc(Long equipoId);
}
