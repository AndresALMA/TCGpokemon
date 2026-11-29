import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

/**
 * Redirige a la pantalla /error ante un fallo de infraestructura del backend:
 * - respuestas 5xx (el servidor falló al procesar la petición), o
 * - status 0 (el servidor no respondió: caído, CORS, o sin red).
 *
 * Los errores 4xx (401, 403, 404, validaciones) NO se interceptan acá: son
 * errores de cliente que cada servicio maneja con su propio mensaje. El error
 * siempre se re-propaga para que el llamador pueda reaccionar además del redirect.
 */
export const serverErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && (error.status >= 500 || error.status === 0)) {
        router.navigate(['/error']);
      }
      return throwError(() => error);
    }),
  );
};
