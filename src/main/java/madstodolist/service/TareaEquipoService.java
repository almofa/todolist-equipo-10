package madstodolist.service;

import madstodolist.dto.ActividadEquipoData;
import madstodolist.dto.ComentarioTareaEquipoData;
import madstodolist.dto.TareaEquipoData;
import madstodolist.model.ActividadEquipo;
import madstodolist.model.ComentarioTareaEquipo;
import madstodolist.model.Equipo;
import madstodolist.model.TareaEquipo;
import madstodolist.model.Usuario;
import madstodolist.repository.ActividadEquipoRepository;
import madstodolist.repository.ComentarioTareaEquipoRepository;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.TareaEquipoRepository;
import madstodolist.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TareaEquipoService {

    // Longitud máxima de la columna titulo (varchar(255))
    private static final int MAX_LONGITUD_TITULO = 255;

    // Columnas del tablero del equipo (historia 009)
    private static final List<String> ESTADOS = Arrays.asList("PENDIENTE", "EN_CURSO", "HECHA");
    // Longitud máxima de un comentario (columna texto varchar(500))
    private static final int MAX_LONGITUD_COMENTARIO = 500;

    @Autowired
    private TareaEquipoRepository tareaEquipoRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ComentarioTareaEquipoRepository comentarioRepository;

    @Autowired
    private ActividadEquipoRepository actividadRepository;

    @Transactional
    public TareaEquipoData crearTareaEquipo(Long idEquipo, Long idUsuario, String titulo) {
        Equipo equipo = buscarEquipo(idEquipo);
        Usuario usuario = comprobarMiembro(equipo, idUsuario);
        if (titulo == null || titulo.trim().isEmpty())
            throw new TareaEquipoServiceException("El título de la tarea no puede estar vacío");
        if (titulo.length() > MAX_LONGITUD_TITULO)
            throw new TareaEquipoServiceException("El título no puede tener más de " + MAX_LONGITUD_TITULO + " caracteres");
        TareaEquipo tarea = new TareaEquipo(equipo, usuario, titulo);
        tareaEquipoRepository.save(tarea);
        registrarActividad(equipo, usuario, "creó la tarea «" + titulo + "»");
        return mapear(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaEquipoData> tareasEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = buscarEquipo(idEquipo);
        comprobarMiembro(equipo, idUsuario);
        return tareaEquipoRepository.findByEquipoIdOrderByIdAsc(idEquipo).stream()
                .map(this::mapear)
                .collect(Collectors.toList());
    }

    @Transactional
    public TareaEquipoData cambiarEstadoTareaEquipo(Long idTarea, Long idUsuario) {
        TareaEquipo tarea = buscarTarea(idTarea);
        Usuario usuario = comprobarMiembro(tarea.getEquipo(), idUsuario);
        tarea.setCompletada(!tarea.isCompletada());
        // La columna del tablero sigue al botón: completada -> HECHA, pendiente -> PENDIENTE
        tarea.setEstado(tarea.isCompletada() ? "HECHA" : "PENDIENTE");
        registrarActividad(tarea.getEquipo(), usuario,
                (tarea.isCompletada() ? "completó" : "reabrió") + " la tarea «" + tarea.getTitulo() + "»");
        return mapear(tarea);
    }

    @Transactional
    // Devuelve el id del equipo al que pertenecía la tarea borrada
    public Long borrarTareaEquipo(Long idTarea, Long idUsuario) {
        TareaEquipo tarea = buscarTarea(idTarea);
        Usuario usuario = comprobarMiembro(tarea.getEquipo(), idUsuario);
        Long idEquipo = tarea.getEquipo().getId();
        tareaEquipoRepository.delete(tarea);
        registrarActividad(tarea.getEquipo(), usuario, "borró la tarea «" + tarea.getTitulo() + "»");
        return idEquipo;
    }

    @Transactional
    public TareaEquipoData asignarTareaEquipo(Long idTarea, Long idUsuario, Long idAsignado) {
        TareaEquipo tarea = buscarTarea(idTarea);
        // Pueden asignar el líder y los colaboradores del equipo (historias 008 y 017)
        Usuario autor = comprobarPuedeAsignar(tarea.getEquipo(), idUsuario);
        // idAsignado null significa dejar la tarea sin asignar
        // Solo se puede asignar a un miembro del equipo (comprobarMiembro lanza la excepción si no lo es)
        Usuario asignado = (idAsignado == null) ? null : comprobarMiembro(tarea.getEquipo(), idAsignado);
        tarea.setAsignado(asignado);
        String titulo = "«" + tarea.getTitulo() + "»";
        registrarActividad(tarea.getEquipo(), autor, asignado == null
                ? "dejó sin asignar la tarea " + titulo
                : "asignó la tarea " + titulo + " a " + nombreVisible(asignado));
        return mapear(tarea);
    }

    @Transactional(readOnly = true)
    public List<TareaEquipoData> tareasAsignadasUsuario(Long idUsuario) {
        if (!usuarioRepository.existsById(idUsuario))
            throw new TareaEquipoServiceException("No existe el usuario " + idUsuario);
        return tareaEquipoRepository.findByAsignadoIdOrderByEquipoNombreAscEquipoIdAscIdAsc(idUsuario).stream()
                .map(this::mapear)
                .collect(Collectors.toList());
    }

    @Transactional
    public TareaEquipoData moverTareaEquipo(Long idTarea, Long idUsuario, String estado) {
        TareaEquipo tarea = buscarTarea(idTarea);
        Usuario usuario = comprobarMiembro(tarea.getEquipo(), idUsuario);
        estado = normalizarEstado(estado);
        boolean estabaCompletada = tarea.isCompletada();
        tarea.setEstado(estado);
        // Hecha y completada son lo mismo
        tarea.setCompletada("HECHA".equals(estado));
        String titulo = "«" + tarea.getTitulo() + "»";
        String descripcion;
        if (tarea.isCompletada())
            descripcion = "completó la tarea " + titulo;
        else if (estabaCompletada)
            descripcion = "reabrió la tarea " + titulo;
        else
            descripcion = "movió la tarea " + titulo + " a " + ("EN_CURSO".equals(estado) ? "En curso" : "Pendiente");
        registrarActividad(tarea.getEquipo(), usuario, descripcion);
        return mapear(tarea);
    }

    // ===== Actividad reciente del equipo (historia 011) =====

    // Las 20 acciones más recientes del equipo, de la más reciente a la más antigua
    @Transactional(readOnly = true)
    public List<ActividadEquipoData> actividadEquipo(Long idEquipo, Long idUsuario) {
        comprobarMiembro(buscarEquipo(idEquipo), idUsuario);
        return actividadRepository.findTop20ByEquipoIdOrderByFechaDescIdDesc(idEquipo).stream()
                .map(this::mapearActividad)
                .collect(Collectors.toList());
    }

    // Se llama al final de cada acción, cuando ya se ha comprobado que es válida
    private void registrarActividad(Equipo equipo, Usuario autor, String descripcion) {
        actividadRepository.save(new ActividadEquipo(equipo, autor, descripcion, LocalDateTime.now()));
    }

    private ActividadEquipoData mapearActividad(ActividadEquipo actividad) {
        ActividadEquipoData data = new ActividadEquipoData();
        data.setId(actividad.getId());
        data.setDescripcion(actividad.getDescripcion());
        data.setFecha(actividad.getFecha());
        data.setAutorId(actividad.getAutor().getId());
        data.setAutorNombre(nombreVisible(actividad.getAutor()));
        return data;
    }

    // ===== Comentarios en las tareas de equipo (historia 010) =====

    // Detalle de una tarea de equipo (solo para los miembros del equipo)
    @Transactional(readOnly = true)
    public TareaEquipoData tareaEquipo(Long idTarea, Long idUsuario) {
        TareaEquipo tarea = buscarTarea(idTarea);
        comprobarMiembro(tarea.getEquipo(), idUsuario);
        return mapear(tarea);
    }

    @Transactional
    public ComentarioTareaEquipoData comentarTareaEquipo(Long idTarea, Long idUsuario, String texto) {
        if (texto == null || texto.trim().isEmpty())
            throw new TareaEquipoServiceException("El comentario no puede estar vacío");
        if (texto.length() > MAX_LONGITUD_COMENTARIO)
            throw new TareaEquipoServiceException("El comentario no puede tener más de " + MAX_LONGITUD_COMENTARIO + " caracteres");
        TareaEquipo tarea = buscarTarea(idTarea);
        Usuario autor = comprobarMiembro(tarea.getEquipo(), idUsuario);
        ComentarioTareaEquipo comentario = new ComentarioTareaEquipo(tarea, autor, texto, LocalDateTime.now());
        comentarioRepository.save(comentario);
        registrarActividad(tarea.getEquipo(), autor, "comentó la tarea «" + tarea.getTitulo() + "»");
        return mapearComentario(comentario);
    }

    @Transactional(readOnly = true)
    public List<ComentarioTareaEquipoData> comentariosTareaEquipo(Long idTarea, Long idUsuario) {
        TareaEquipo tarea = buscarTarea(idTarea);
        comprobarMiembro(tarea.getEquipo(), idUsuario);
        return comentarioRepository.findByTareaIdOrderByFechaAscIdAsc(idTarea).stream()
                .map(this::mapearComentario)
                .collect(Collectors.toList());
    }

    private ComentarioTareaEquipoData mapearComentario(ComentarioTareaEquipo comentario) {
        ComentarioTareaEquipoData data = new ComentarioTareaEquipoData();
        data.setId(comentario.getId());
        data.setTexto(comentario.getTexto());
        data.setFecha(comentario.getFecha());
        data.setAutorId(comentario.getAutor().getId());
        data.setAutorNombre(nombreVisible(comentario.getAutor()));
        return data;
    }

    // Convierte la entidad en el DTO que se pasa a la vista
    private TareaEquipoData mapear(TareaEquipo tarea) {
        TareaEquipoData data = new TareaEquipoData();
        data.setId(tarea.getId());
        data.setTitulo(tarea.getTitulo());
        data.setCompletada(tarea.isCompletada());
        data.setEstado(tarea.getEstado());
        data.setEquipoId(tarea.getEquipo().getId());
        data.setEquipoNombre(tarea.getEquipo().getNombre());
        data.setCreadorId(tarea.getCreador().getId());
        data.setCreadorNombre(nombreVisible(tarea.getCreador()));
        if (tarea.getAsignado() != null) {
            data.setAsignadoId(tarea.getAsignado().getId());
            data.setAsignadoNombre(nombreVisible(tarea.getAsignado()));
        }
        // Se cuenta dentro de la transacción, porque la relación es LAZY
        data.setNumComentarios(tarea.getComentarios().size());
        return data;
    }

    // Devuelve el usuario si es el líder o un colaborador del equipo; si no, lanza una excepción
    private Usuario comprobarPuedeAsignar(Equipo equipo, Long idUsuario) {
        Usuario lider = equipo.getLider();
        if (lider != null && lider.getId().equals(idUsuario))
            return lider;
        return equipo.getColaboradores().stream()
                .filter(colaborador -> colaborador.getId().equals(idUsuario))
                .findFirst()
                .orElseThrow(() -> new TareaEquipoServiceException(
                        "Solo el líder o un colaborador del equipo puede realizar esta acción"));
    }

    // Nombre del usuario, o su email si no tiene nombre
    private String nombreVisible(Usuario usuario) {
        return usuario.getNombre() != null ? usuario.getNombre() : usuario.getEmail();
    }

    // Devuelve el estado en mayúsculas o lanza una excepción si no es una columna del tablero
    private String normalizarEstado(String estado) {
        String normalizado = (estado == null) ? "" : estado.trim().toUpperCase();
        if (!ESTADOS.contains(normalizado))
            throw new TareaEquipoServiceException("Estado no válido: " + estado + " (debe ser PENDIENTE, EN_CURSO o HECHA)");
        return normalizado;
    }

    private TareaEquipo buscarTarea(Long idTarea) {
        return tareaEquipoRepository.findById(idTarea)
                .orElseThrow(() -> new TareaEquipoServiceException("No existe la tarea de equipo " + idTarea));
    }

    private Equipo buscarEquipo(Long idEquipo) {
        return equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new TareaEquipoServiceException("No existe el equipo " + idEquipo));
    }

    // Devuelve el usuario si existe y pertenece al equipo; si no, lanza una excepción
    private Usuario comprobarMiembro(Equipo equipo, Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new TareaEquipoServiceException("No existe el usuario " + idUsuario));
        if (!equipo.getUsuarios().contains(usuario))
            throw new TareaEquipoServiceException("El usuario " + idUsuario + " no pertenece al equipo " + equipo.getId());
        return usuario;
    }
}
