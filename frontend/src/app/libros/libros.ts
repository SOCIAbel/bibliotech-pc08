import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Libro, LibroService } from './libro.service';
import { SesionService } from '../sesion/sesion.service';

/** Rechaza valores formados solo por espacios. */
export function sinEspacios(control: AbstractControl): ValidationErrors | null {
  const valor = control.value;
  return typeof valor === 'string' && valor.length > 0 && valor.trim().length === 0
    ? { required: true }
    : null;
}

/** Pantalla 1 · Catálogo de libros (ruta /libros) — RN-01. */
@Component({
  selector: 'app-libros',
  imports: [ReactiveFormsModule],
  templateUrl: './libros.html',
  styleUrl: './libros.css',
})
export class Libros implements OnInit {
  private readonly libroService = inject(LibroService);
  private readonly fb = inject(FormBuilder);
  protected readonly sesion = inject(SesionService);

  readonly libros = signal<Libro[]>([]);
  readonly mensaje = signal('');
  readonly error = signal('');
  readonly enviado = signal(false);

  readonly form = this.fb.nonNullable.group({
    isbn: ['', [Validators.required, sinEspacios]],
    titulo: ['', [Validators.required, sinEspacios]],
    autor: ['', [Validators.required, sinEspacios]],
    ejemplaresDisponibles: [1, [Validators.required, Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.libroService.listar().subscribe({
      next: (libros) => this.libros.set(libros),
      error: () => this.error.set('No se pudo cargar el catálogo de libros.'),
    });
  }

  mostrarError(campo: string, tipo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.hasError(tipo) && (control.touched || this.enviado());
  }

  registrar(): void {
    this.enviado.set(true);
    this.mensaje.set('');
    this.error.set('');
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.libroService.registrar(this.form.getRawValue()).subscribe({
      next: (libro) => {
        this.mensaje.set(`Libro "${libro.titulo}" registrado (${libro.estado}).`);
        this.form.reset();
        this.enviado.set(false);
        this.cargar();
      },
      error: (e: HttpErrorResponse) =>
        this.error.set(e.error?.mensaje ?? 'No se pudo registrar el libro.'),
    });
  }
}
