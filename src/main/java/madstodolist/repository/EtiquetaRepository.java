package madstodolist.repository;

import madstodolist.model.Etiqueta;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface EtiquetaRepository extends CrudRepository<Etiqueta, Long> {
    // Spring Data genera la consulta a partir del nombre del método
    List<Etiqueta> findByUsuarioIdOrderByNombreAsc(Long usuarioId);

    boolean existsByUsuarioIdAndNombre(Long usuarioId, String nombre);
}
