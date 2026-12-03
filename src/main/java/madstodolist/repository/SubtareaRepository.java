package madstodolist.repository;

import madstodolist.model.Subtarea;
import org.springframework.data.repository.CrudRepository;
import java.util.List;

public interface SubtareaRepository extends CrudRepository<Subtarea, Long> {
    List<Subtarea> findByTareaIdOrderByIdAsc(Long tareaId);
}