import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const exigeLogin: CanActivateFn = () =>
  inject(AuthService).usuario() ? true : inject(Router).createUrlTree(['/login']);

export const somenteVisitante: CanActivateFn = () =>
  inject(AuthService).usuario() ? inject(Router).createUrlTree(['/']) : true;

export const exigeSenhaDefinitiva: CanActivateFn = () =>
  inject(AuthService).usuario()?.senhaProvisoria ? inject(Router).createUrlTree(['/senha']) : true;

/** Só evita mostrar a página; quem protege os dados é a API. */
export const somenteAdmin: CanActivateFn = () =>
  inject(AuthService).usuario()?.papel === 'ADMIN' ? true : inject(Router).createUrlTree(['/']);
