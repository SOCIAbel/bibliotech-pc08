package upeu.bibliotech_v2.integracion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import upeu.bibliotech_v2.controller.LibroController;
import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.exception.RecursoNoEncontradoException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.seguridad.RespuestaSeguridad;
import upeu.bibliotech_v2.seguridad.SeguridadConfig;
import upeu.bibliotech_v2.service.LibroService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** @WebMvcTest + MockMvc sobre el controlador de libros (Sesión 4). El servicio se simula. */
@WebMvcTest(LibroController.class)
@Import({SeguridadConfig.class, RespuestaSeguridad.class})
@WithMockUser(roles = SeguridadConfig.BIBLIOTECARIO)
@DisplayName("Controlador: /api/libros")
class LibroControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibroService libroService;

    @Test
    @DisplayName("GET /api/libros -> 200 con la lista y el estado calculado")
    void listaLibros() throws Exception {
        // Arrange
        when(libroService.listar()).thenReturn(List.of(
                new Libro("978-1", "Effective Java", "Bloch", 5),
                new Libro("978-2", "Design Patterns", "Gamma", 0)));
        // Act + Assert
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].isbn").value("978-1"))
                .andExpect(jsonPath("$[0].estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$[1].estado").value("NO DISPONIBLE"));
    }

    @Test
    @DisplayName("POST /api/libros válido -> 201")
    void registraLibro() throws Exception {
        // Arrange
        Libro guardado = new Libro("978-3", "Clean Code", "Martin", 2);
        guardado.setId(10L);
        when(libroService.registrar(any(Libro.class))).thenReturn(guardado);
        // Act + Assert
        mockMvc.perform(post("/api/libros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-3\",\"titulo\":\"Clean Code\",\"autor\":\"Martin\",\"ejemplaresDisponibles\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
        verify(libroService).registrar(any(Libro.class));
    }

    @Test
    @DisplayName("POST /api/libros sin ISBN -> 400 con mensaje")
    void rechazaDatoInvalido() throws Exception {
        // Arrange
        when(libroService.registrar(any(Libro.class)))
                .thenThrow(new DatosInvalidosException("El ISBN es obligatorio"));
        // Act + Assert
        mockMvc.perform(post("/api/libros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Sin ISBN\",\"autor\":\"X\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ISBN es obligatorio"));
    }

    @Test
    @DisplayName("POST /api/libros con ISBN duplicado -> 409")
    void rechazaDuplicado() throws Exception {
        // Arrange
        when(libroService.registrar(any(Libro.class)))
                .thenThrow(new ReglaNegocioException("Ya existe un libro con el ISBN 978-1"));
        // Act + Assert
        mockMvc.perform(post("/api/libros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-1\",\"titulo\":\"T\",\"autor\":\"A\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("GET /api/libros/{id} inexistente -> 404")
    void libroNoEncontrado() throws Exception {
        // Arrange
        when(libroService.buscarPorId(999L))
                .thenThrow(new RecursoNoEncontradoException("El libro no existe"));
        // Act + Assert
        mockMvc.perform(get("/api/libros/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El libro no existe"));
    }
}
