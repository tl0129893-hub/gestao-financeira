import { Routes } from '@angular/router';
import {
  exigeLogin,
  exigeSenhaDefinitiva,
  somenteAdmin,
  somenteVisitante,
} from './core/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [somenteVisitante],
    loadComponent: () => import('./paginas/login/login').then((m) => m.Login),
  },
  {
    path: 'senha',
    canActivate: [exigeLogin],
    loadComponent: () => import('./paginas/senha/senha').then((m) => m.Senha),
  },
  {
    path: '',
    canActivate: [exigeLogin, exigeSenhaDefinitiva],
    children: [
      {
        path: 'usuarios',
        canActivate: [somenteAdmin],
        loadComponent: () => import('./paginas/usuarios/usuarios').then((m) => m.Usuarios),
      },
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('./paginas/inicio/inicio').then((m) => m.Inicio),
      },
      {
        path: 'lancamentos',
        loadComponent: () => import('./paginas/lancamentos/lancamentos').then((m) => m.Lancamentos),
      },
      {
        path: 'transferencias',
        loadComponent: () =>
          import('./paginas/transferencias/transferencias').then((m) => m.Transferencias),
      },
      {
        path: 'contas',
        loadComponent: () => import('./paginas/contas/contas').then((m) => m.Contas),
      },
      {
        path: 'categorias',
        loadComponent: () => import('./paginas/categorias/categorias').then((m) => m.Categorias),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
