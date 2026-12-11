package madstodolist.repository;

import madstodolist.model.Tarea;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface TareaRepository extends CrudRepository<Tarea, Long> {
    List<Tarea> findByUsuarioIdAndCompletadaOrderByIdAsc(Long usuarioId, boolean completada);

    List<Tarea> findByUsuarioIdAndPrioridadOrderByIdAsc(Long usuarioId, String prioridad);

    List<Tarea> findByUsuarioIdAndCompletadaAndPrioridadOrderByIdAsc(Long usuarioId, boolean completada, String prioridad);

    List<Tarea> findByUsuarioIdAndDificultadOrderByIdAsc(Long usuarioId, String dificultad);

    List<Tarea> findByUsuarioIdAndCompletadaAndDificultadOrderByIdAsc(Long usuarioId, boolean completada, String dificultad);

    List<Tarea> findByUsuarioIdAndEliminadaFalseOrderByIdAsc(Long usuarioId);

    List<Tarea> findByUsuarioIdAndEliminadaTrueOrderByFechaEliminacionDesc(Long usuarioId);

    long countByUsuarioIdAndCompletada(Long usuarioId, boolean completada);
}