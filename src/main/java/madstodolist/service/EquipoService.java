package madstodolist.service;

import madstodolist.dto.EquipoData;
import madstodolist.dto.UsuarioData;
import madstodolist.model.Equipo;
import madstodolist.model.Usuario;
import madstodolist.repository.EquipoRepository;
import madstodolist.repository.UsuarioRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EquipoService {

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Transactional
    public EquipoData crearEquipo(String nombre) {
        return crearEquipo(nombre, null);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, String descripcion) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new EquipoServiceException("El nombre del equipo no puede estar vacío");
        }
        Equipo equipo = new Equipo(nombre, descripcion);
        equipoRepository.save(equipo);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional
    public EquipoData crearEquipo(String nombre, String descripcion, Long idUsuarioCreador) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new EquipoServiceException("El nombre del equipo no puede estar vacío");
        }
        Equipo equipo = new Equipo(nombre, descripcion);

        if (idUsuarioCreador != null) {
            Usuario creador = usuarioRepository.findById(idUsuarioCreador)
                    .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));
            equipo.setLider(creador);
            equipo.addUsuario(creador);
        }

        equipoRepository.save(equipo);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional(readOnly = true)
    public EquipoData recuperarEquipo(Long id) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional(readOnly = true)
    public List<EquipoData> findAllOrdenadoPorNombre() {
        List<Equipo> equipos = equipoRepository.findByOrderByNombreAsc();
        return equipos.stream()
                .map(equipo -> {
                    EquipoData equipoData = modelMapper.map(equipo, EquipoData.class);
                    // Contamos los miembros dentro de la transacción (la relación es LAZY)
                    equipoData.setNumMiembros(equipo.getUsuarios().size());
                    return equipoData;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void añadirUsuarioAEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));

        if (equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario ya pertenece al equipo");
        }

        equipo.addUsuario(usuario);
    }

    @Transactional
    public void eliminarUsuarioDeEquipo(Long idEquipo, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));

        if (!equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario no pertenece al equipo");
        }

        boolean eraLider = equipo.getLider() != null && equipo.getLider().getId().equals(idUsuario);

        equipo.removeUsuario(usuario);
        // Si era colaborador, deja de serlo (historia 017)
        equipo.getColaboradores().remove(usuario);

        // Las tareas del equipo que tenía asignadas quedan sin asignar
        equipo.getTareas().stream()
                .filter(tarea -> usuario.equals(tarea.getAsignado()))
                .forEach(tarea -> tarea.setAsignado(null));

        if (eraLider) {
            Usuario siguienteLider = equipo.getUsuarios().stream().findFirst().orElse(null);
            equipo.setLider(siguienteLider);
            equipo.getColaboradores().remove(siguienteLider);
            equipoRepository.save(equipo);
        }
    }

    @Transactional
    public void asignarLiderInicial(Long idEquipo, Long idNuevoLider) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));

        if (equipo.getLider() != null) {
            throw new EquipoServiceException("El equipo ya tiene un líder asignado; usa transferir liderazgo");
        }

        Usuario nuevoLider = usuarioRepository.findById(idNuevoLider)
                .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));

        if (!equipo.getUsuarios().contains(nuevoLider)) {
            throw new EquipoServiceException("El usuario debe pertenecer al equipo para ser líder");
        }

        equipo.setLider(nuevoLider);
        equipoRepository.save(equipo);
    }

    @Transactional(readOnly = true)
    public List<UsuarioData> usuariosEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));

        return equipo.getUsuarios().stream()
                .map(usuario -> modelMapper.map(usuario, UsuarioData.class))
                .collect(Collectors.toList());
    }

    // El líder hace colaborador a un miembro del equipo (historia 017)
    @Transactional
    public void hacerColaborador(Long idEquipo, Long idLider, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        comprobarLiderEquipo(equipo, idLider);
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));
        if (!equipo.getUsuarios().contains(usuario)) {
            throw new EquipoServiceException("El usuario no pertenece al equipo");
        }
        if (usuario.equals(equipo.getLider())) {
            throw new EquipoServiceException("El usuario ya es el líder del equipo");
        }
        equipo.getColaboradores().add(usuario);
    }

    // El líder quita el rol de colaborador; el usuario sigue siendo miembro (historia 017)
    @Transactional
    public void quitarColaborador(Long idEquipo, Long idLider, Long idUsuario) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        comprobarLiderEquipo(equipo, idLider);
        equipo.getColaboradores().removeIf(usuario -> usuario.getId().equals(idUsuario));
    }

    // Lanza una excepción si el usuario no es el líder del equipo
    private void comprobarLiderEquipo(Equipo equipo, Long idUsuario) {
        if (equipo.getLider() == null || !equipo.getLider().getId().equals(idUsuario)) {
            throw new EquipoServiceException("Solo el líder del equipo puede gestionar los colaboradores");
        }
    }

    // Colaboradores del equipo (historia 017)
    @Transactional(readOnly = true)
    public List<UsuarioData> colaboradoresEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        return equipo.getColaboradores().stream()
                .map(usuario -> modelMapper.map(usuario, UsuarioData.class))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EquipoData> equiposUsuario(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EquipoServiceException("Usuario no encontrado"));

        return usuario.getEquipos().stream()
                .map(equipo -> modelMapper.map(equipo, EquipoData.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public EquipoData modificarEquipo(Long idEquipo, String nuevoNombre) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        return modificarEquipo(idEquipo, nuevoNombre, equipo.getDescripcion());
    }

    @Transactional
    public EquipoData modificarEquipo(Long idEquipo, String nuevoNombre, String nuevaDescripcion) {
        Equipo equipo = equipoRepository.findById(idEquipo)
                .orElseThrow(() -> new EquipoServiceException("Equipo no encontrado"));
        equipo.setNombre(nuevoNombre);
        equipo.setDescripcion(nuevaDescripcion);
        equipoRepository.save(equipo);
        return modelMapper.map(equipo, EquipoData.class);
    }

    @Transactional
    public void borrarEquipo(Long idEquipo) {
        Equipo equipo = equipoRepository.findById(idEquipo).orElse(null);
        if (equipo == null) {
            throw new EquipoServiceException("Equipo no encontrado");
        }
        equipoRepository.delete(equipo);
    }

    @Transactional
    public Equipo transferirLiderazgo(Long equipoId, Long nuevoLiderId, Long usuarioActualId) {
        Equipo equipo = equipoRepository.findById(equipoId)
                .orElseThrow(() -> new IllegalArgumentException("El equipo no existe"));

        if (equipo.getLider() == null || !equipo.getLider().getId().equals(usuarioActualId)) {
            throw new SecurityException("Solo el líder actual puede transferir el liderazgo");
        }

        if (equipo.getLider().getId().equals(nuevoLiderId)) {
            throw new IllegalArgumentException("Ya eres el líder actual del equipo");
        }

        Usuario nuevoLider = usuarioRepository.findById(nuevoLiderId)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe"));

        if (!equipo.getUsuarios().contains(nuevoLider)) {
            throw new IllegalArgumentException("El nuevo líder debe pertenecer al equipo");
        }

        equipo.setLider(nuevoLider);
        // El nuevo líder deja de ser colaborador (historia 017)
        equipo.getColaboradores().remove(nuevoLider);
        return equipoRepository.save(equipo);
    }

}