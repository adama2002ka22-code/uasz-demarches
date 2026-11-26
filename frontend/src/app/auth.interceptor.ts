import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { API } from './auth.service';
import { ecrireSession, lireSession } from './session.storage';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const session = lireSession();

  if (session && (req.url.startsWith(API) || req.url.startsWith('/api'))) {
    req = req.clone({ setHeaders: { Authorization: `Bearer ${session.token}` } });
  }

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      // Jeton expire ou invalide (hors page de connexion) : retour a la connexion
      if (err.status === 401 && !req.url.includes('/api/auth/')) {
        ecrireSession(null);
        router.navigate(['/login']);
      }
      return throwError(() => err);
    })
  );
};
