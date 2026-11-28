import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Libro } from '../libros/libro.service';

export interface Estudiante {
  id?: number;
  dni: string;
  nombre: string;
  estado?: 'ACTIVO' | 'INACTIVO';
}

export interface Prestamo {
  id: number;
  fechaPrestamo: string;
  /** RN-05: fecha límite de devolución (fecha de préstamo + 7 días). */
  fechaVencimiento?: string | null;
  estado: 'ACTIVO' | 'DEVUELTO';
  estudiante: Estudiante;
  libro: Libro;
}

@Injectable({ providedIn: 'root' })
export class PrestamoService {
  private readonly http = inject(HttpClient);
  static readonly URL = '/api/prestamos';
  static readonly URL_ESTUDIANTES = '/api/estudiantes';

  listar(): Observable<Prestamo[]> {
    return this.http.get<Prestamo[]>(PrestamoService.URL);
  }

  /** RN-03 */
  registrar(estudianteId: number, libroId: number): Observable<Prestamo> {
    return this.http.post<Prestamo>(PrestamoService.URL, { estudianteId, libroId });
  }

  /** RN-04 */
  devolver(prestamoId: number): Observable<Prestamo> {
    return this.http.put<Prestamo>(`${PrestamoService.URL}/${prestamoId}/devolucion`, null);
  }

  listarEstudiantes(): Observable<Estudiante[]> {
    return this.http.get<Estudiante[]>(PrestamoService.URL_ESTUDIANTES);
  }

  /** RN-02 */
  registrarEstudiante(estudiante: Estudiante): Observable<Estudiante> {
    return this.http.post<Estudiante>(PrestamoService.URL_ESTUDIANTES, estudiante);
  }
}
