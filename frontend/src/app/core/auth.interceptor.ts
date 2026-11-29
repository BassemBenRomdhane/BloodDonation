import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { SessionService } from './session.service';

/** Adds the JWT; a 401 on a protected call (expired token / blocked account) forces a logout. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const store = inject(SessionService);
  const router = inject(Router);
  const token = store.session()?.token;
  const authed = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
  return next(authed).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse && err.status === 401 && token && !req.url.endsWith('/auth/login')) {
        store.set(null);
        router.navigateByUrl('/login');
      }
      return throwError(() => err);
    }),
  );
};
