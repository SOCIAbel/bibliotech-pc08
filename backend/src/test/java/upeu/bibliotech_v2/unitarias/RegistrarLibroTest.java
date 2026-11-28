package upeu.bibliotech_v2.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.service.LibroService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * RN-01 Registrar libro. Casos CP01 a CP06 de la Sesión 1 automatizados con patrón AAA,
 * más casos de borde (0 y 1 ejemplares, ISBN con solo espacios).
 */
@DisplayName("RN-01 Registrar libro")
class RegistrarLibroTest {

    private LibroRepository libroRepository;
    private LibroService libroService;

    @BeforeEach
    void preparar() {
        libroRepository = Mockito.mock(LibroRepository.class);
        when(libroRepository.save(any(Libro.class))).thenAnswer(inv -> inv.getArgument(0));
        libroService = new LibroService(libroRepository);
    }

    @Test
    @DisplayName("CP01: libro con datos válidos se registra y queda DISPONIBLE")
    void cp01_libroValidoSeRegistra() {
        // Arrange
        Libro libro = new Libro("978-0134685991", "Effective Java", "Joshua Bloch", 5);
        // Act
        Libro registrado = libroService.registrar(libro);
        // Assert
        assertEquals("978-0134685991", registrado.getIsbn());
        assertEquals(Libro.DISPONIBLE, registrado.getEstado());
    }

    @ParameterizedTest(name = "CP02: ISBN [{0}] es rechazado")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void cp02_isbnObligatorio(String isbn) {
        // Arrange
        Libro libro = new Libro(isbn, "Clean Code", "Robert C. Martin", 2);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> libroService.registrar(libro));
        // Assert
        assertEquals("El ISBN es obligatorio", error.getMessage());
    }

    @Test
    @DisplayName("CP03: ISBN duplicado es rechazado")
    void cp03_isbnDuplicado() {
        // Arrange
        when(libroRepository.existsByIsbn("978-0132350884")).thenReturn(true);
        Libro libro = new Libro("978-0132350884", "Clean Code", "Robert C. Martin", 2);
        // Act
        ReglaNegocioException error =
                assertThrows(ReglaNegocioException.class, () -> libroService.registrar(libro));
        // Assert
        assertTrue(error.getMessage().contains("978-0132350884"));
    }

    @Test
    @DisplayName("CP04: título vacío es rechazado")
    void cp04_tituloObligatorio() {
        // Arrange
        Libro libro = new Libro("978-1", "", "Autor", 1);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> libroService.registrar(libro));
        // Assert
        assertEquals("El título es obligatorio", error.getMessage());
    }

    @Test
    @DisplayName("CP05: autor vacío es rechazado")
    void cp05_autorObligatorio() {
        // Arrange
        Libro libro = new Libro("978-2", "Titulo", null, 1);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> libroService.registrar(libro));
        // Assert
        assertEquals("El autor es obligatorio", error.getMessage());
    }

    @Test
    @DisplayName("CP06: ejemplares negativos (-1) son rechazados")
    void cp06_ejemplaresNegativos() {
        // Arrange
        Libro libro = new Libro("978-3", "Titulo", "Autor", -1);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> libroService.registrar(libro));
        // Assert
        assertEquals("Los ejemplares no pueden ser negativos", error.getMessage());
    }

    @Test
    @DisplayName("Borde: 0 ejemplares es válido y el estado es NO DISPONIBLE")
    void borde_ceroEjemplares() {
        // Arrange
        Libro libro = new Libro("978-4", "Titulo", "Autor", 0);
        // Act
        Libro registrado = libroService.registrar(libro);
        // Assert
        assertEquals(Libro.NO_DISPONIBLE, registrado.getEstado());
    }

    @Test
    @DisplayName("Borde: 1 ejemplar deja el libro DISPONIBLE")
    void borde_unEjemplar() {
        // Arrange
        Libro libro = new Libro(" 978-5 ", "Titulo", "Autor", 1);
        // Act
        Libro registrado = libroService.registrar(libro);
        // Assert
        assertEquals(Libro.DISPONIBLE, registrado.getEstado());
        assertEquals("978-5", registrado.getIsbn(), "El ISBN se guarda sin espacios");
    }

    @Test
    @DisplayName("Un libro nulo es rechazado")
    void libroNulo() {
        // Arrange + Act + Assert
        assertThrows(DatosInvalidosException.class, () -> libroService.registrar(null));
    }
}
