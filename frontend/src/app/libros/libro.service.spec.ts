import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Libro, LibroService } from './libro.service';

describe('LibroService (HttpTestingController)', () => {
  let service: LibroService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(LibroService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('GET /api/libros devuelve la lista con su estado', () => {
    // Arrange
    const respuesta: Libro[] = [
      { id: 1, isbn: '978-1', titulo: 'Effective Java', autor: 'Bloch', ejemplaresDisponibles: 5, estado: 'DISPONIBLE' },
    ];
    let recibido: Libro[] = [];
    // Act
    service.listar().subscribe((l) => (recibido = l));
    const req = http.expectOne('/api/libros');
    req.flush(respuesta);
    // Assert
    expect(req.request.method).toBe('GET');
    expect(recibido).toEqual(respuesta);
  });

  it('POST /api/libros envía el libro en el cuerpo y recibe 201', () => {
    // Arrange
    const nuevo: Libro = { isbn: '978-2', titulo: 'Clean Code', autor: 'Martin', ejemplaresDisponibles: 2 };
    let creado: Libro | undefined;
    // Act
    service.registrar(nuevo).subscribe((l) => (creado = l));
    const req = http.expectOne('/api/libros');
    req.flush({ ...nuevo, id: 7, estado: 'DISPONIBLE' }, { status: 201, statusText: 'Created' });
    // Assert
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(nuevo);
    expect(creado?.id).toBe(7);
  });

  it('POST /api/libros propaga el 400 del backend', () => {
    // Arrange
    let status = 0;
    // Act
    service.registrar({ isbn: '', titulo: 'X', autor: 'Y', ejemplaresDisponibles: 1 }).subscribe({
      error: (e) => (status = e.status),
    });
    http.expectOne('/api/libros').flush({ mensaje: 'El ISBN es obligatorio' }, { status: 400, statusText: 'Bad Request' });
    // Assert
    expect(status).toBe(400);
  });
});
