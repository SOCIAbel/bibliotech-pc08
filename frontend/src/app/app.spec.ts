import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes)],
    }).compileComponents();
  });

  it('muestra el título y la navegación a las dos pantallas', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.querySelector('h1')?.textContent).toContain('BiblioTech');
    expect(html.querySelector('[data-cy=nav-libros]')?.getAttribute('href')).toBe('/libros');
    expect(html.querySelector('[data-cy=nav-prestamos]')?.getAttribute('href')).toBe('/prestamos');
  });
});
