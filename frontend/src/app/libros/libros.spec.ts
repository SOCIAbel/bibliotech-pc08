import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Libros } from './libros';
import { Libro } from './libro.service';

const CATALOGO: Libro[] = [
  { id: 1, isbn: '978-1', titulo: 'Effective Java', autor: 'Bloch', ejemplaresDisponibles: 5, estado: 'DISPONIBLE' },
  { id: 2, isbn: '978-2', titulo: 'Design Patterns', autor: 'Gamma', ejemplaresDisponibles: 0, estado: 'NO DISPONIBLE' },
];

describe('Pantalla 1 · Catálogo de libros', () => {
  let fixture: ComponentFixture<Libros>;
  let component: Libros;
  let http: HttpTestingController;
  let html: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Libros],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(Libros);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    html = fixture.nativeElement;
    fixture.detectChanges(); // ngOnInit -> GET /api/libros
    http.expectOne('/api/libros').flush(CATALOGO);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  const escribir = (selector: string, valor: string) => {
    const input = html.querySelector<HTMLInputElement>(selector)!;
    input.value = valor;
    input.dispatchEvent(new Event('input'));
  };

  const enviar = () => {
    html.querySelector<HTMLButtonElement>('[data-cy=btn-registrar-libro]')!.click();
    fixture.detectChanges();
  };

  it('A01: sin sesión de BIBLIOTECARIO avisa que solo ese rol registra libros', () => {
    expect(html.querySelector('[data-cy=aviso-libros]')?.textContent).toContain('BIBLIOTECARIO');
  });

  it('lista los libros del backend con su estado', () => {
    // Assert
    const filas = html.querySelectorAll('[data-cy=tabla-libros] tbody tr');
    expect(filas.length).toBe(2);
    expect(filas[0].textContent).toContain('Effective Java');
    expect(filas[1].textContent).toContain('NO DISPONIBLE');
  });

  it('muestra error si falta el ISBN y no llama al backend', () => {
    // Arrange
    escribir('#titulo', 'Clean Code');
    escribir('#autor', 'Martin');
    // Act
    enviar();
    // Assert
    expect(component.form.controls.isbn.hasError('required')).toBe(true);
    expect(html.querySelector('[data-cy=error-isbn]')?.textContent).toContain('El ISBN es obligatorio');
    http.expectNone('/api/libros');
  });

  it('rechaza ejemplares negativos', () => {
    // Arrange
    escribir('#isbn', '978-3');
    escribir('#titulo', 'Clean Code');
    escribir('#autor', 'Martin');
    escribir('#ejemplares', '-1');
    // Act
    enviar();
    // Assert
    expect(component.form.invalid).toBe(true);
    expect(html.querySelector('[data-cy=error-ejemplares]')).not.toBeNull();
  });

  it('marca como obligatorios título y autor si solo tienen espacios', () => {
    // Arrange
    escribir('#isbn', '978-3');
    escribir('#titulo', '   ');
    escribir('#autor', '');
    // Act
    enviar();
    // Assert
    expect(html.querySelector('[data-cy=error-titulo]')).not.toBeNull();
    expect(html.querySelector('[data-cy=error-autor]')).not.toBeNull();
  });

  it('con datos válidos hace POST, muestra el mensaje y recarga la lista', () => {
    // Arrange
    escribir('#isbn', '978-3');
    escribir('#titulo', 'Clean Code');
    escribir('#autor', 'Martin');
    escribir('#ejemplares', '0');
    // Act
    enviar();
    const post = http.expectOne((r) => r.method === 'POST' && r.url === '/api/libros');
    expect(post.request.body).toEqual({ isbn: '978-3', titulo: 'Clean Code', autor: 'Martin', ejemplaresDisponibles: 0 });
    post.flush({ ...post.request.body, id: 3, estado: 'NO DISPONIBLE' }, { status: 201, statusText: 'Created' });
    http.expectOne((r) => r.method === 'GET').flush(CATALOGO);
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=mensaje-libro]')?.textContent).toContain('Clean Code');
  });

  it('muestra el mensaje del backend cuando el ISBN está duplicado (409)', () => {
    // Arrange
    escribir('#isbn', '978-1');
    escribir('#titulo', 'Copia');
    escribir('#autor', 'Alguien');
    // Act
    enviar();
    http.expectOne('/api/libros').flush(
      { mensaje: 'Ya existe un libro con el ISBN 978-1' },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();
    // Assert
    expect(html.querySelector('[data-cy=error-libro]')?.textContent).toContain('Ya existe un libro con el ISBN 978-1');
  });
});
