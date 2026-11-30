import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { SesionService, codificarBasic } from './sesion.service';
import { autenticacionInterceptor } from './autenticacion.interceptor';

describe('A01 · Sesión del personal', () => {
  let sesion: SesionService;
  let http: HttpTestingController;
  let cliente: HttpClient;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([autenticacionInterceptor])), provideHttpClientTesting()],
    });
    sesion = TestBed.inject(SesionService);
    http = TestBed.inject(HttpTestingController);
    cliente = TestBed.inject(HttpClient);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  const iniciarComo = (usuario: string, roles: string[]) => {
    sesion.iniciar(usuario, 'una-clave-larga').subscribe();
    http.expectOne(SesionService.URL).flush({ usuario, roles });
  };

  it('codifica usuario:clave en Base64 con UTF-8 (admite ñ)', () => {
    expect(codificarBasic('asistente', 'clave')).toBe(btoa('asistente:clave'));
    expect(atob(codificarBasic('ñandú', 'x'))).toBe('Ã±andÃº:x');
  });

  it('inicia sesión con GET /api/sesion y guarda usuario y roles', () => {
    sesion.iniciar('bibliotecario', 'una-clave-larga').subscribe();
    const req = http.expectOne(SesionService.URL);
    expect(req.request.headers.get('Authorization')).toBe(`Basic ${btoa('bibliotecario:una-clave-larga')}`);
    req.flush({ usuario: 'bibliotecario', roles: ['BIBLIOTECARIO'] });
    expect(sesion.sesion()?.usuario).toBe('bibliotecario');
    expect(sesion.esBibliotecario()).toBe(true);
    expect(sessionStorage.getItem('bibliotech.sesion')).toContain('bibliotecario');
  });

  it('con clave incorrecta (401) no guarda ninguna sesión', () => {
    let error = 0;
    sesion.iniciar('bibliotecario', 'mala').subscribe({ error: (e) => (error = e.status) });
    http.expectOne(SesionService.URL).flush({ mensaje: 'Debe iniciar sesión' }, { status: 401, statusText: 'Unauthorized' });
    expect(error).toBe(401);
    expect(sesion.sesion()).toBeNull();
    expect(sessionStorage.getItem('bibliotech.sesion')).toBeNull();
  });

  it('el interceptor agrega Authorization solo a /api/ y solo con sesión', () => {
    cliente.get('/api/prestamos').subscribe();
    expect(http.expectOne('/api/prestamos').request.headers.has('Authorization')).toBe(false);

    iniciarComo('asistente', ['ASISTENTE']);
    expect(sesion.esBibliotecario()).toBe(false);
    cliente.get('/api/prestamos').subscribe();
    expect(http.expectOne('/api/prestamos').request.headers.get('Authorization')).toBe(`Basic ${btoa('asistente:una-clave-larga')}`);
    cliente.get('https://otro-sitio.example/datos').subscribe();
    expect(http.expectOne('https://otro-sitio.example/datos').request.headers.has('Authorization')).toBe(false);
  });

  it('si la API responde 401 con la sesión guardada (clave cambiada), la sesión se cierra', () => {
    iniciarComo('asistente', ['ASISTENTE']);
    cliente.get('/api/prestamos').subscribe({ error: () => undefined });
    http.expectOne('/api/prestamos').flush({ mensaje: 'Debe iniciar sesión' }, { status: 401, statusText: 'Unauthorized' });
    expect(sesion.sesion()).toBeNull();
  });

  it('cerrar() borra la sesión guardada', () => {
    iniciarComo('bibliotecario', ['BIBLIOTECARIO']);
    sesion.cerrar();
    expect(sesion.sesion()).toBeNull();
    expect(sessionStorage.getItem('bibliotech.sesion')).toBeNull();
  });
});
