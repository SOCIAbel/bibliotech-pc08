import { Component, effect, inject, signal, untracked } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Libro, LibroService } from '../libros/libro.service';
import { Estudiante, Prestamo, PrestamoService } from './prestamo.service';
import { SesionService } from '../sesion/sesion.service';

interface Aviso {
  texto: string;
  ok: boolean;
}

/** Pantalla 2 · Registrar préstamo (ruta /prestamos) — RN-02, RN-03 y RN-04. */
@Component({
  selector: 'app-prestamos',
  imports: [FormsModule],
  templateUrl: './prestamos.html',
  styleUrl: './prestamos.css',
})
export class Prestamos {
  private readonly prestamoService = inject(PrestamoService);
  private readonly libroService = inject(LibroService);
  private readonly sesion = inject(SesionService);

  readonly libros = signal<Libro[]>([]);
  readonly estudiantes = signal<Estudiante[]>([]);
  readonly prestamos = signal<Prestamo[]>([]);
  readonly avisoEstudiante = signal<Aviso | null>(null);
  readonly avisoPrestamo = signal<Aviso | null>(null);
  /** A01: mensaje del backend (401/403) cuando no hay sesión o el rol no alcanza. */
  readonly avisoAcceso = signal('');

  dni = '';
  nombre = '';
  estudianteId: number | null = null;
  libroId: number | null = null;

  constructor() {
    // Carga al abrir la pantalla y vuelve a cargar cuando se inicia o cierra sesión
    effect(() => {
      this.sesion.sesion();
      untracked(() => this.cargar());
    });
  }

  cargar(): void {
    this.libroService.listar().subscribe((l) => this.libros.set(l));
    this.prestamoService.listarEstudiantes().subscribe({
      next: (e) => {
        this.estudiantes.set(e);
        this.avisoAcceso.set('');
      },
      error: (e: HttpErrorResponse) => this.sinAcceso(e),
    });
    this.prestamoService.listar().subscribe({
      next: (p) => this.prestamos.set(p),
      error: (e: HttpErrorResponse) => this.sinAcceso(e),
    });
  }

  registrarEstudiante(): void {
    this.prestamoService.registrarEstudiante({ dni: this.dni, nombre: this.nombre }).subscribe({
      next: (e) => {
        this.avisoEstudiante.set({ texto: `Estudiante ${e.nombre} registrado (${e.estado}).`, ok: true });
        this.dni = '';
        this.nombre = '';
        this.cargar();
      },
      error: (e: HttpErrorResponse) =>
        this.avisoEstudiante.set({ texto: this.mensajeDe(e, 'No se pudo registrar el estudiante.'), ok: false }),
    });
  }

  registrarPrestamo(): void {
    if (this.estudianteId == null || this.libroId == null) {
      this.avisoPrestamo.set({ texto: 'Seleccione un estudiante y un libro.', ok: false });
      return;
    }
    this.prestamoService.registrar(this.estudianteId, this.libroId).subscribe({
      next: (p) => {
        this.avisoPrestamo.set({
          texto: `Préstamo #${p.id} registrado. Quedan ${p.libro.ejemplaresDisponibles} ejemplares de "${p.libro.titulo}".`,
          ok: true,
        });
        this.cargar();
      },
      error: (e: HttpErrorResponse) =>
        this.avisoPrestamo.set({ texto: this.mensajeDe(e, 'No se pudo registrar el préstamo.'), ok: false }),
    });
  }

  devolver(prestamo: Prestamo): void {
    this.prestamoService.devolver(prestamo.id).subscribe({
      next: () => {
        this.avisoPrestamo.set({ texto: `Préstamo #${prestamo.id} devuelto.`, ok: true });
        this.cargar();
      },
      error: (e: HttpErrorResponse) =>
        this.avisoPrestamo.set({ texto: this.mensajeDe(e, 'No se pudo devolver el libro.'), ok: false }),
    });
  }

  /** RN-05: un préstamo ACTIVO cuya fecha de vencimiento ya pasó (el que vence hoy aún no). */
  estaVencido(prestamo: Prestamo, hoy: Date = new Date()): boolean {
    if (prestamo.estado !== 'ACTIVO' || !prestamo.fechaVencimiento) {
      return false;
    }
    const mes = String(hoy.getMonth() + 1).padStart(2, '0');
    const dia = String(hoy.getDate()).padStart(2, '0');
    return prestamo.fechaVencimiento < `${hoy.getFullYear()}-${mes}-${dia}`;
  }

  private sinAcceso(e: HttpErrorResponse): void {
    this.estudiantes.set([]);
    this.prestamos.set([]);
    this.avisoAcceso.set(this.mensajeDe(e, 'No se pudieron cargar los estudiantes y préstamos.'));
  }

  private mensajeDe(e: HttpErrorResponse, porDefecto: string): string {
    return e.error?.mensaje ?? porDefecto;
  }
}
