package madstodolist.service;

import madstodolist.dto.EtiquetaData;
import madstodolist.dto.UsuarioData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/clean-db.sql")
public class EtiquetaServiceTest {

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    EtiquetaService etiquetaService;

    Long addUsuarioBD() {
        UsuarioData usuario = new UsuarioData();
        usuario.setEmail("user@ua");
        usuario.setPassword("123");
        return usuarioService.registrar(usuario).getId();
    }

    @Test
    public void testNuevaEtiquetaUsuario() {
        // GIVEN
        // Un usuario en la base de datos,

        Long usuarioId = addUsuarioBD();

        // WHEN
        // creamos una etiqueta para ese usuario,

        EtiquetaData etiqueta = etiquetaService.nuevaEtiquetaUsuario(usuarioId, "Universidad", "#ff0000");

        // THEN
        // se devuelve la etiqueta guardada con su id, nombre, color y usuario.

        assertThat(etiqueta.getId()).isNotNull();
        assertThat(etiqueta.getNombre()).isEqualTo("Universidad");
        assertThat(etiqueta.getColor()).isEqualTo("#ff0000");
        assertThat(etiqueta.getUsuarioId()).isEqualTo(usuarioId);
    }
}
