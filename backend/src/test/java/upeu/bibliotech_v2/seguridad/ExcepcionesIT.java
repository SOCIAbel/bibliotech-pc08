package upeu.bibliotech_v2.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.model.Prestamo;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * A10 – Mal manejo de condiciones excepcionales. Cada condición anómala debe terminar con el código
 * HTTP correcto, un mensaje seguro (sin trazas ni SQL) y sin dejar datos a medias.
 * El repositorio de préstamos se simula solo para provocar una falla interna a mitad de la transacción.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = SeguridadConfig.BIBLIOTECARIO)
@DisplayName("A10 · Condiciones excepcionales")
class ExcepcionesIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LibroRepository libroRepository;
    @Autowired
    private EstudianteRepository estudianteRepository;
    @MockitoBean
    private PrestamoRepository prestamoRepository;

    private Libro libro;
    private Estudiante estudiante;

    @BeforeEach
    void prepararDatos() {
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
        libro = libroRepository.save(new Libro("978-700", "Excepciones", "OWASP", 3));
        estudiante = estudianteRepository.save(new Estudiante("70000701", "Luis Rojas", Estudiante.ACTIVO));
    }

    @Test
    @DisplayName("Falla interna a mitad del préstamo -> 500 genérico con código y el stock NO queda descontado")
    void fallaInternaHaceRollback() throws Exception {
        when(prestamoRepository.save(any(Prestamo.class)))
                .thenThrow(new IllegalStateException("Fallo simulado: SELECT * FROM prestamos (conexión perdida)"));
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estudianteId\":" + estudiante.getId() + ",\"libroId\":" + libro.getId() + "}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value(startsWith("Ocurrió un error interno. Código de seguimiento: ")))
                .andExpect(content().string(not(containsString("SELECT"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));
        assertEquals(3, libroRepository.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles(),
                "@Transactional revierte el descuento de stock");
    }

    @Test
    @DisplayName("JSON mal formado -> 400 con mensaje uniforme")
    void jsonMalFormado() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content("{\"estudianteId\": 1, \"libroId\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("ISBN de 25 caracteres -> 400 (antes llegaba a la base de datos)")
    void isbnDemasiadoLargo() throws Exception {
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"9780134685991-ISBN-LARGO-X\",\"titulo\":\"T\",\"autor\":\"A\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ISBN solo admite letras, dígitos y guiones (máximo 20 caracteres)"));
        assertEquals(1, libroRepository.count());
    }

    @Test
    @DisplayName("Libro inexistente -> 404; método no declarado -> 403 (denegar por defecto); contenido no JSON -> 415")
    void codigosCorrectos() throws Exception {
        mockMvc.perform(get("/api/libros/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El libro no existe"));
        mockMvc.perform(put("/api/libros"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/libros").contentType(MediaType.TEXT_PLAIN).content("isbn=1"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.mensaje").value("Tipo de contenido no soportado"));
    }
}
