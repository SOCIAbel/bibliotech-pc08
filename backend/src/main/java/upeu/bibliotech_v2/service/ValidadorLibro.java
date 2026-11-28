package upeu.bibliotech_v2.service;

import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.model.Libro;

/** RN-01: validaciones de formato de un libro (sin acceso a base de datos). */
public final class ValidadorLibro {

    private ValidadorLibro() {
    }

    public static void validar(Libro libro) {
        if (libro == null) {
            throw new DatosInvalidosException("Los datos del libro son obligatorios");
        }
        if (estaVacio(libro.getIsbn())) {
            throw new DatosInvalidosException("El ISBN es obligatorio");
        }
        if (estaVacio(libro.getTitulo())) {
            throw new DatosInvalidosException("El título es obligatorio");
        }
        if (estaVacio(libro.getAutor())) {
            throw new DatosInvalidosException("El autor es obligatorio");
        }
        if (libro.getEjemplaresDisponibles() < 0) {
            throw new DatosInvalidosException("Los ejemplares no pueden ser negativos");
        }
    }

    static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
