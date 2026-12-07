import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { routes } from '../app.routes';
import { AuthService, Usuario } from './auth.service';

describe('guards', () => {
  async function abrir(url: string, dados: Partial<Usuario> | null) {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    if (dados) {
      TestBed.inject(AuthService).restaurarSessao().subscribe();
      TestBed.inject(HttpTestingController)
        .expectOne(`${environment.apiUrl}/auth/me`)
        .flush({ id: 1, nome: 'Ana', papel: 'USUARIO', senhaProvisoria: false, ...dados });
    }
    const router = TestBed.inject(Router);
    await router.navigateByUrl(url);
    return router.url;
  }

  it('leva visitante ao login', async () => {
    expect(await abrir('/contas', null)).toBe('/login');
  });

  it('exige a troca da senha provisória', async () => {
    expect(await abrir('/contas', { senhaProvisoria: true })).toBe('/senha');
  });

  it('abre a gestão de usuários só para administradores', async () => {
    expect(await abrir('/usuarios', { papel: 'USUARIO' })).toBe('/');
  });

  it('permite ao administrador gerenciar usuários', async () => {
    expect(await abrir('/usuarios', { papel: 'ADMIN' })).toBe('/usuarios');
  });
});
