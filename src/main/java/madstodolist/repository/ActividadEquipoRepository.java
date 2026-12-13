package madstodolist.repository;

import madstodolist.model.ActividadEquipo;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface ActividadEquipoRepository extends CrudRepository<ActividadEquipo, Long> {
    // Las 20 actividades más recientes de un equipo (y por id si tienen la misma fecha)
    List<ActividadEquipo> findTop20ByEquipoIdOrderByFechaDescIdDesc(Long equipoId);
}
