import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

/** Volta ao login quando a API recusa a sessão. As rotas /auth tratam o próprio 401. */
export const sessaoExpiradaInterceptor: HttpInterceptorFn = (req, next) => {
  const { apiUrl } = environment;
  if (!req.url.startsWith(`${apiUrl}/`) || req.url.startsWith(`${apiUrl}/auth/`)) {
    return next(req);
  }

  const auth = inject(AuthService);
  const router = inject(Router);
  return next(req).pipe(
    tap({
      error: (erro: unknown) => {
        if (erro instanceof HttpErrorResponse && erro.status === 401) {
          auth.encerrarSessaoLocal();
          void router.navigateByUrl('/login');
        }
      },
    }),
  );
};
