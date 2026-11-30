import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { Prestamos } from './prestamos';
import { Prestamo } from './prestamo.service';

const LIBRO = { id: 1, isbn: '978-1', titulo: 'Effective Java', autor: 'Bloch', ejemplaresDisponibles: 5 };
const ESTUDIANTE = { id: 1, dni: '70000001', nombre: 'Juan Perez', estado: 'ACTIVO' as const };
const PRESTAMO: Prestamo = {
  id: 4,
  fechaPrestamo: '2026-11-28',
  estado: 'ACTIVO',
  estudiante: ESTUDIANTE,
  libro: { ...LIBRO, ejemplaresDisponibles: 4 },
};

describe('Pantalla 2 · Registrar préstamo', () => {
  let fixture: ComponentFixture<Prestamos>;
  let component: Prestamos;
  let http: HttpTestingController;
  let html: HTMLElement;

  /** Responde las tres cargas iniciales (libros, estudiantes, préstamos). */
  const responderCarga = (prestamos: Prestamo[] = []) => {
    http.expectOne('/api/libros').flush([LIBRO]);
    http.expectOne((r) => r.method === 'GET' && r.url === '/api/estudiantes').flush([ESTUDIANTE]);
    http.expectOne((r) => r.method === 'GET' && r.url === '/api/prestamos').flush(prestamos);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Prestamos],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(Prestamos);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    html = fixture.nativeElement;
    fixture.detectChanges();
    responderCarga([PRESTAMO]);
  });

  afterEach(() => http.verify());

  const ultimoPost = (url: string): TestRequest => http.expectOne((r) => r.method === 'POST' && r.url === url);

  it('registra un préstamo y muestra cuántos ejemplares quedan (RN-03)', () => {
    // Arrange
    component.estudianteId = 1;
    component.libroId = 1;
    // Act
    component.registrarPrestamo();
    const req = ultimoPost('/api/prestamos');
    expect(req.request.body).toEqual({ estudianteId: 1, libroId: 1 });
    req.flush(PRESTAMO, { status: 201, statusText: 'Created' });
    responderCarga([PRESTAMO]);
    // Assert
    expect(html.querySelector('[data-cy=mensaje-prestamo]')?.textContent).toContain('Quedan 4 ejemplares');
  });

  it('muestra el mensaje de la regla cuando el backend rechaza el préstamo (409)', () => {
    // Arrange
    component.estudianteId = 1;
    component.libroId = 1;
    // Act
    component.registrarPrestamo();
    ultimoPost('/api/prestamos').flush(
      { mensaje: 'El estudiante ya tiene 3 préstamos activos' },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();
    // Assert
    const aviso = html.querySelector('[data-cy=mensaje-prestamo]')!;
    expect(aviso.textContent).toContain('El estudiante ya tiene 3 préstamos activos');
    expect(aviso.classList).toContain('error');
  });

  it('pide seleccionar estudiante y libro antes de llamar al backend', () => {
    // Act
    component.registrarPrestamo();
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=mensaje-prestamo]')?.textContent).toContain('Seleccione');
    http.expectNone('/api/prestamos');
  });

  it('devuelve un préstamo con PUT y muestra el aviso (RN-04)', () => {
    // Act
    html.querySelector<HTMLButtonElement>('[data-cy=btn-devolver]')!.click();
    const put = http.expectOne('/api/prestamos/4/devolucion');
    expect(put.request.method).toBe('PUT');
    put.flush({ ...PRESTAMO, estado: 'DEVUELTO' });
    responderCarga([{ ...PRESTAMO, estado: 'DEVUELTO' }]);
    // Assert
    expect(html.querySelector('[data-cy=mensaje-prestamo]')?.textContent).toContain('devuelto');
    expect(html.querySelector('[data-cy=btn-devolver]')).toBeNull();
  });

  it('muestra 404 del backend al devolver un préstamo inexistente', () => {
    // Act
    component.devolver({ ...PRESTAMO, id: 99 });
    http.expectOne('/api/prestamos/99/devolucion').flush(
      { mensaje: 'El préstamo no existe' },
      { status: 404, statusText: 'Not Found' },
    );
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=mensaje-prestamo]')?.textContent).toContain('El préstamo no existe');
  });

  it('registra un estudiante y muestra su estado ACTIVO (RN-02)', () => {
    // Arrange
    component.dni = '70000010';
    component.nombre = 'Ana Torres';
    // Act
    component.registrarEstudiante();
    ultimoPost('/api/estudiantes').flush(
      { id: 2, dni: '70000010', nombre: 'Ana Torres', estado: 'ACTIVO' },
      { status: 201, statusText: 'Created' },
    );
    responderCarga([PRESTAMO]);
    // Assert
    expect(html.querySelector('[data-cy=mensaje-estudiante]')?.textContent).toContain('Ana Torres registrado (ACTIVO)');
    expect(component.dni).toBe('');
  });

  it('muestra el error de DNI duplicado', () => {
    // Arrange
    component.dni = '70000001';
    component.nombre = 'Otro';
    // Act
    component.registrarEstudiante();
    ultimoPost('/api/estudiantes').flush({ mensaje: 'Ya existe un estudiante con el DNI 70000001' }, { status: 409, statusText: 'Conflict' });
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=mensaje-estudiante]')?.textContent).toContain('Ya existe un estudiante');
  });

  it('A01: sin sesión muestra el aviso del backend (401) y no lista estudiantes ni préstamos', () => {
    // Act: el backend rechaza las consultas con datos personales
    component.cargar();
    http.expectOne('/api/libros').flush([LIBRO]);
    const rechazo = { mensaje: 'Debe iniciar sesión para realizar esta operación' };
    http.expectOne((r) => r.url === '/api/estudiantes').flush(rechazo, { status: 401, statusText: 'Unauthorized' });
    http.expectOne((r) => r.method === 'GET' && r.url === '/api/prestamos').flush(rechazo, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=aviso-acceso]')?.textContent).toContain('Debe iniciar sesión');
    expect(component.estudiantes()).toEqual([]);
    expect(component.prestamos()).toEqual([]);
  });

  describe('RN-05 · préstamos vencidos', () => {
    const HOY = new Date(2026, 10, 28); // 28/11/2026

    it('un préstamo ACTIVO que venció ayer está vencido; uno que vence hoy, no', () => {
      expect(component.estaVencido({ ...PRESTAMO, fechaVencimiento: '2026-11-27' }, HOY)).toBe(true);
      expect(component.estaVencido({ ...PRESTAMO, fechaVencimiento: '2026-11-28' }, HOY)).toBe(false);
    });

    it('un préstamo DEVUELTO o sin fecha de vencimiento nunca está vencido', () => {
      expect(component.estaVencido({ ...PRESTAMO, estado: 'DEVUELTO', fechaVencimiento: '2026-01-01' }, HOY)).toBe(false);
      expect(component.estaVencido({ ...PRESTAMO, fechaVencimiento: null }, HOY)).toBe(false);
    });

    it('marca VENCIDO en la tabla y muestra el rechazo del backend', () => {
      // Arrange: se recarga la tabla con un préstamo vencido hace meses
      component.cargar();
      responderCarga([{ ...PRESTAMO, fechaVencimiento: '2026-01-10' }]);
      component.estudianteId = 1;
      component.libroId = 1;
      // Act
      component.registrarPrestamo();
      ultimoPost('/api/prestamos').flush(
        { mensaje: 'El estudiante tiene préstamos vencidos: debe devolverlos antes de solicitar otro' },
        { status: 409, statusText: 'Conflict' },
      );
      fixture.detectChanges();
      // Assert
      expect(html.querySelector('[data-cy=prestamo-vencido]')?.textContent).toContain('VENCIDO');
      expect(html.querySelector('[data-cy=mensaje-prestamo]')?.textContent).toContain('préstamos vencidos');
    });
  });
});
