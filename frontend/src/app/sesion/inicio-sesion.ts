import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { SesionService } from './sesion.service';

/** Inicio de sesión del personal (encabezado de la aplicación). */
@Component({
  selector: 'app-inicio-sesion',
  imports: [FormsModule],
  templateUrl: './inicio-sesion.html',
  styleUrl: './inicio-sesion.css',
})
export class InicioSesion {
  protected readonly sesion = inject(SesionService);

  usuario = '';
  clave = '';
  readonly error = signal('');
  readonly enviando = signal(false);

  ingresar(): void {
    if (!this.usuario.trim() || !this.clave) {
      this.error.set('Ingrese usuario y clave.');
      return;
    }
    this.enviando.set(true);
    this.sesion.iniciar(this.usuario.trim(), this.clave).subscribe({
      next: () => {
        this.clave = '';
        this.error.set('');
        this.enviando.set(false);
      },
      error: (e: HttpErrorResponse) => {
        this.clave = '';
        this.enviando.set(false);
        this.error.set(e.status === 401 ? 'Usuario o clave incorrectos.' : 'No se pudo iniciar sesión.');
      },
    });
  }

  cerrar(): void {
    this.sesion.cerrar();
    this.usuario = '';
  }
}
