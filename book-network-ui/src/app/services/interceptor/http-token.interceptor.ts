import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { TokenService } from '../token/token.service';

export const httpTokenInterceptor: HttpInterceptorFn = (req, next) => {
  // On the auth routes a 401 means "wrong password", not "session expired"
  if (req.url.includes('/auth/')) {
    return next(req);
  }

  const tokenService = inject(TokenService);
  const router = inject(Router);
  const token = tokenService.token;
  const request = token
    ? req.clone({ headers: req.headers.set('Authorization', `Bearer ${token}`) })
    : req;

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        tokenService.clear();
        router.navigate(['login'], { queryParams: token ? { expired: true } : {} });
      }
      return throwError(() => error);
    })
  );
};
