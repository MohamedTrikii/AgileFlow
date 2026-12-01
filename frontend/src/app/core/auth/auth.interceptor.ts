import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from './auth.service';

/**
 * Adds `Authorization: Bearer …` to calls to our API only, never to other hosts.
 * A 401 on any API call except the login itself means the session is no longer valid.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!isApiCall(req.url)) {
    return next(req);
  }
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.accessToken();
  const request = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(request).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse && err.status === 401 && !isLoginCall(req.url)) {
        auth.requireLogin(router.url, { expired: token !== null });
      }
      return throwError(() => err);
    }),
  );
};

export function isApiCall(url: string): boolean {
  return url.startsWith(`${environment.apiUrl}/`);
}

function isLoginCall(url: string): boolean {
  return url === `${environment.apiUrl}/auth/login`;
}
