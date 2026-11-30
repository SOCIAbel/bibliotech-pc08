package upeu.bibliotech_v2.service;

import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.model.Libro;

import java.util.regex.Pattern;

/** RN-01: validaciones de formato de un libro (sin acceso a base de datos). */
public final class ValidadorLibro {

    /** A05: lista blanca del ISBN (letras, dígitos y guiones) con el largo de la columna isbn VARCHAR(20). */
    private static final Pattern ISBN = Pattern.compile("[0-9A-Za-z-]{1,20}");

    /** A10: largo de las columnas de texto; un valor más largo se rechaza antes de llegar a la base de datos. */
    static final int LONGITUD_MAXIMA_TEXTO = 255;

    private ValidadorLibro() {
    }

    public static void validar(Libro libro) {
        if (libro == null) {
            throw new DatosInvalidosException("Los datos del libro son obligatorios");
        }
        if (estaVacio(libro.getIsbn())) {
            throw new DatosInvalidosException("El ISBN es obligatorio");
        }
        if (!ISBN.matcher(libro.getIsbn().trim()).matches()) {
            throw new DatosInvalidosException("El ISBN solo admite letras, dígitos y guiones (máximo 20 caracteres)");
        }
        if (estaVacio(libro.getTitulo())) {
            throw new DatosInvalidosException("El título es obligatorio");
        }
        validarLongitud(libro.getTitulo(), "El título");
        if (estaVacio(libro.getAutor())) {
            throw new DatosInvalidosException("El autor es obligatorio");
        }
        validarLongitud(libro.getAutor(), "El autor");
        if (libro.getEjemplaresDisponibles() < 0) {
            throw new DatosInvalidosException("Los ejemplares no pueden ser negativos");
        }
    }

    static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    static void validarLongitud(String valor, String campo) {
        if (valor.length() > LONGITUD_MAXIMA_TEXTO) {
            throw new DatosInvalidosException(campo + " no puede superar " + LONGITUD_MAXIMA_TEXTO + " caracteres");
        }
    }
}
