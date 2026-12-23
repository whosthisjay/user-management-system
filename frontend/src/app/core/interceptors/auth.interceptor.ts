import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, shareReplay, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

let refreshInFlight$: Observable<string> | null = null;

function isAuthEndpoint(url: string): boolean {
  return (
    url.includes('/auth/login') ||
    url.includes('/auth/register') ||
    url.includes('/auth/refresh') ||
    url.includes('/auth/logout')
  );
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (isAuthEndpoint(req.url)) {
    return next(req);
  }

  const token = authService.accessToken();
  const authReq = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        error.status === 401 &&
        authService.refreshToken()
      ) {
        if (!refreshInFlight$) {
          refreshInFlight$ = authService.refreshAccessToken().pipe(
            map((res) => res.accessToken),
            shareReplay(1),
            finalize(() => {
              refreshInFlight$ = null;
            })
          );
        }

        return refreshInFlight$.pipe(
          switchMap((newAccessToken) =>
            next(req.clone({ setHeaders: { Authorization: `Bearer ${newAccessToken}` } }))
          ),
          catchError((refreshErr) => {
            authService.clearSession();
            void router.navigate(['/login']);
            return throwError(() => refreshErr);
          })
        );
      }

      return throwError(() => error);
    })
  );
};
