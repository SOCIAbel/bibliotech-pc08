import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, map, tap } from 'rxjs';

/** Sesión del personal de la biblioteca (A01). El token es "usuario:clave" en Base64 (HTTP Basic). */
export interface Sesion {
  usuario: string;
  roles: string[];
  token: string;
}

const CLAVE_ALMACEN = 'bibliotech.sesion';

/** Codifica "usuario:clave" en Base64 admitiendo tildes y ñ (UTF-8). */
export function codificarBasic(usuario: string, clave: string): string {
  let binario = '';
  new TextEncoder().encode(`${usuario}:${clave}`).forEach((b) => (binario += String.fromCodePoint(b)));
  return btoa(binario);
}

function leerAlmacen(): Sesion | null {
  try {
    const guardada = sessionStorage.getItem(CLAVE_ALMACEN);
    return guardada ? (JSON.parse(guardada) as Sesion) : null;
  } catch {
    return null;
  }
}

/**
 * Inicia y cierra la sesión. Se guarda en sessionStorage (se borra al cerrar la pestaña);
 * el backend vuelve a comprobar usuario, clave y rol en cada petición.
 */
@Injectable({ providedIn: 'root' })
export class SesionService {
  static readonly URL = '/api/sesion';
  private readonly http = inject(HttpClient);
  private readonly actual = signal<Sesion | null>(leerAlmacen());

  readonly sesion = this.actual.asReadonly();
  readonly esBibliotecario = computed(() => this.actual()?.roles.includes('BIBLIOTECARIO') ?? false);

  get token(): string | null {
    return this.actual()?.token ?? null;
  }

  iniciar(usuario: string, clave: string): Observable<Sesion> {
    const token = codificarBasic(usuario, clave);
    const headers = new HttpHeaders({ Authorization: `Basic ${token}` });
    return this.http.get<{ usuario: string; roles: string[] }>(SesionService.URL, { headers }).pipe(
      map((r) => ({ usuario: r.usuario, roles: r.roles, token })),
      tap((s) => {
        sessionStorage.setItem(CLAVE_ALMACEN, JSON.stringify(s));
        this.actual.set(s);
      }),
    );
  }

  cerrar(): void {
    sessionStorage.removeItem(CLAVE_ALMACEN);
    this.actual.set(null);
  }
}
