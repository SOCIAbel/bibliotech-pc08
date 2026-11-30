import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { SesionService } from './sesion.service';

/**
 * Agrega la cabecera Authorization solo a las peticiones a la propia API (/api/...), nunca a otros
 * dominios. Si el backend responde 401 con la sesión guardada (clave cambiada), la sesión se cierra.
 */
export const autenticacionInterceptor: HttpInterceptorFn = (req, next) => {
  const sesion = inject(SesionService);
  const token = sesion.token;
  const conToken = !!token && req.url.startsWith('/api/') && !req.headers.has('Authorization');
  const peticion = conToken ? req.clone({ setHeaders: { Authorization: `Basic ${token}` } }) : req;
  return next(peticion).pipe(
    catchError((e: unknown) => {
      if (conToken && e instanceof HttpErrorResponse && e.status === 401) {
        sesion.cerrar();
      }
      return throwError(() => e);
    }),
  );
};
