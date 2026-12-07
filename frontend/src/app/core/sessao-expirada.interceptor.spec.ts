import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';
import { credentialsInterceptor } from './credentials.interceptor';
import { sessaoExpiradaInterceptor } from './sessao-expirada.interceptor';

describe('sessaoExpiradaInterceptor', () => {
  it('encerra a sessão e volta ao login quando a API responde 401', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'login', children: [] }]),
        provideHttpClient(withInterceptors([credentialsInterceptor, sessaoExpiradaInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    const auth = TestBed.inject(AuthService);
    const http = TestBed.inject(HttpTestingController);
    auth.login('ana@example.com', 'segredo').subscribe();
    const login = http.expectOne(`${environment.apiUrl}/auth/login`);
    expect(login.request.withCredentials).toBe(true);
    login.flush({ id: 1, nome: 'Ana', email: 'ana@example.com', papel: 'USUARIO' });

    TestBed.inject(HttpClient)
      .get(`${environment.apiUrl}/contas`)
      .subscribe({ error: () => undefined });
    http
      .expectOne(`${environment.apiUrl}/contas`)
      .flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.usuario()).toBeNull();
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/login'));
  });
});
