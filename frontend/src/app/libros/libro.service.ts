import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Libro {
  id?: number;
  isbn: string;
  titulo: string;
  autor: string;
  ejemplaresDisponibles: number;
  /** Calculado por el backend a partir de los ejemplares (CA-06 / CA-07). */
  estado?: 'DISPONIBLE' | 'NO DISPONIBLE';
}

@Injectable({ providedIn: 'root' })
export class LibroService {
  private readonly http = inject(HttpClient);
  static readonly URL = '/api/libros';

  listar(): Observable<Libro[]> {
    return this.http.get<Libro[]>(LibroService.URL);
  }

  registrar(libro: Libro): Observable<Libro> {
    return this.http.post<Libro>(LibroService.URL, libro);
  }
}
