import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { InicioSesion } from './inicio-sesion';
import { SesionService } from './sesion.service';

describe('A01 · Inicio de sesión (encabezado)', () => {
  let fixture: ComponentFixture<InicioSesion>;
  let component: InicioSesion;
  let http: HttpTestingController;
  let html: HTMLElement;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [InicioSesion],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    fixture = TestBed.createComponent(InicioSesion);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    html = fixture.nativeElement;
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  it('pide usuario y clave antes de llamar al backend', () => {
    component.ingresar();
    fixture.detectChanges();
    expect(html.querySelector('[data-cy=error-sesion]')?.textContent).toContain('Ingrese usuario y clave');
    http.expectNone(SesionService.URL);
  });

  it('con clave incorrecta muestra el error y limpia la clave', () => {
    component.usuario = 'bibliotecario';
    component.clave = 'equivocada';
    component.ingresar();
    http.expectOne(SesionService.URL).flush({ mensaje: 'x' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    expect(html.querySelector('[data-cy=error-sesion]')?.textContent).toContain('Usuario o clave incorrectos');
    expect(component.clave).toBe('');
  });

  it('con credenciales válidas muestra el usuario y su rol; cerrar sesión vuelve al formulario', () => {
    component.usuario = 'asistente';
    component.clave = 'una-clave-larga';
    component.ingresar();
    http.expectOne(SesionService.URL).flush({ usuario: 'asistente', roles: ['ASISTENTE'] });
    fixture.detectChanges();
    expect(html.querySelector('[data-cy=usuario-sesion]')?.textContent).toContain('asistente · ASISTENTE');
    html.querySelector<HTMLButtonElement>('[data-cy=btn-cerrar-sesion]')!.click();
    fixture.detectChanges();
    expect(html.querySelector('[data-cy=form-sesion]')).not.toBeNull();
  });
});
