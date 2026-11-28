package upeu.bibliotech_v2.service;

import org.springframework.stereotype.Service;
import upeu.bibliotech_v2.exception.RecursoNoEncontradoException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.repository.LibroRepository;

import java.util.List;

@Service
public class LibroService {

    private final LibroRepository libroRepository;

    public LibroService(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    public List<Libro> listar() {
        return libroRepository.findAll();
    }

    public Libro buscarPorId(Long id) {
        return libroRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El libro no existe"));
    }

    /** RN-01: registra un libro válido con ISBN único. */
    public Libro registrar(Libro libro) {
        ValidadorLibro.validar(libro);
        libro.setIsbn(libro.getIsbn().trim());
        if (libroRepository.existsByIsbn(libro.getIsbn())) {
            throw new ReglaNegocioException("Ya existe un libro con el ISBN " + libro.getIsbn());
        }
        libro.setId(null);
        return libroRepository.save(libro);
    }
}
