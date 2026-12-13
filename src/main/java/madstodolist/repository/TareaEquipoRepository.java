package madstodolist.repository;

import madstodolist.model.TareaEquipo;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface TareaEquipoRepository extends CrudRepository<TareaEquipo, Long> {
    // Tareas de un equipo en orden de creación
    List<TareaEquipo> findByEquipoIdOrderByIdAsc(Long equipoId);

    // Tareas asignadas a un usuario, ordenadas por el nombre del equipo, por el id del equipo
    // (para que no se mezclen dos equipos con el mismo nombre) y por orden de creación
    List<TareaEquipo> findByAsignadoIdOrderByEquipoNombreAscEquipoIdAscIdAsc(Long asignadoId);
}
