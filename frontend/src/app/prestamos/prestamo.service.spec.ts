import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PrestamoService } from './prestamo.service';

describe('PrestamoService (HttpTestingController)', () => {
  let service: PrestamoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PrestamoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('registrar hace POST /api/prestamos con estudianteId y libroId', () => {
    service.registrar(1, 2).subscribe();
    const req = http.expectOne('/api/prestamos');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ estudianteId: 1, libroId: 2 });
    req.flush({ id: 1 });
  });

  it('devolver hace PUT /api/prestamos/{id}/devolucion', () => {
    service.devolver(5).subscribe();
    const req = http.expectOne('/api/prestamos/5/devolucion');
    expect(req.request.method).toBe('PUT');
    req.flush({ id: 5, estado: 'DEVUELTO' });
  });

  it('listar y registrarEstudiante usan GET /api/prestamos y POST /api/estudiantes', () => {
    service.listar().subscribe();
    service.registrarEstudiante({ dni: '70000010', nombre: 'Ana' }).subscribe();
    expect(http.expectOne('/api/prestamos').request.method).toBe('GET');
    const post = http.expectOne('/api/estudiantes');
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({ dni: '70000010', nombre: 'Ana' });
    post.flush({ id: 9, dni: '70000010', nombre: 'Ana', estado: 'ACTIVO' });
  });
});
