package upeu.bibliotech_v2.unitarias;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.seguridad.PropiedadesSeguridad;
import upeu.bibliotech_v2.service.ValidadorEstudiante;
import upeu.bibliotech_v2.service.ValidadorLibro;

import static org.junit.jupiter.api.Assertions.*;

/** A05/A10: listas blancas y límites de longitud de las entradas (sin Spring ni base de datos). */
@DisplayName("Validación de entradas (A05 / A10)")
class ValidacionEntradasTest {

    @ParameterizedTest(name = "DNI [{0}] es rechazado")
    @ValueSource(strings = {"7000000", "700000011", "7000000A", "' OR '1'='1", "70000001;--"})
    void dniFueraDeLaListaBlanca(String dni) {
        DatosInvalidosException error = assertThrows(DatosInvalidosException.class,
                () -> ValidadorEstudiante.validar(new Estudiante(dni, "Ana Torres", null)));
        assertEquals("El DNI debe tener exactamente 8 dígitos", error.getMessage());
    }

    @Test
    @DisplayName("DNI de 8 dígitos con espacios alrededor es válido (se recorta)")
    void dniValido() {
        assertDoesNotThrow(() -> ValidadorEstudiante.validar(new Estudiante(" 70000001 ", "Ana Torres", null)));
    }

    @ParameterizedTest(name = "ISBN [{0}] es rechazado")
    @ValueSource(strings = {"9780134685991-ISBN-LARGO", "978' OR '1'='1", "978 013", "<b>978</b>"})
    void isbnFueraDeLaListaBlanca(String isbn) {
        assertThrows(DatosInvalidosException.class,
                () -> ValidadorLibro.validar(new Libro(isbn, "Titulo", "Autor", 1)));
    }

    @Test
    @DisplayName("ISBN de exactamente 20 caracteres es válido (límite de la columna)")
    void isbnEnElLimite() {
        assertDoesNotThrow(() -> ValidadorLibro.validar(new Libro("978-0134685991-ABCD", "Titulo", "Autor", 1)));
    }

    @Test
    @DisplayName("Título, autor y nombre de 256 caracteres son rechazados; 255 se aceptan")
    void longitudMaxima() {
        String limite = "a".repeat(255);
        String excedido = "a".repeat(256);
        assertDoesNotThrow(() -> ValidadorLibro.validar(new Libro("978-1", limite, limite, 1)));
        assertThrows(DatosInvalidosException.class, () -> ValidadorLibro.validar(new Libro("978-1", excedido, "Autor", 1)));
        assertThrows(DatosInvalidosException.class, () -> ValidadorLibro.validar(new Libro("978-1", "Titulo", excedido, 1)));
        assertThrows(DatosInvalidosException.class,
                () -> ValidadorEstudiante.validar(new Estudiante("70000001", excedido, null)));
    }

    @Test
    @DisplayName("A02: una cuenta sin clave o con clave corta queda deshabilitada (falla cerrada)")
    void cuentaConClaveDebil() {
        assertFalse(new PropiedadesSeguridad.Cuenta("bibliotecario", null).habilitada());
        assertFalse(new PropiedadesSeguridad.Cuenta("bibliotecario", "123456").habilitada());
        assertFalse(new PropiedadesSeguridad.Cuenta(" ", "una-clave-bastante-larga").habilitada());
        assertTrue(new PropiedadesSeguridad.Cuenta("bibliotecario", "una-clave-bastante-larga").habilitada());
    }
}
