import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth.service';
import { Login } from './login';

describe('Login', () => {
  const url = `${environment.apiUrl}/auth/login`;

  async function enviar(email: string, senha: string) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: '', children: [] }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    const fixture = TestBed.createComponent(Login);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const preencher = (tipo: string, valor: string) => {
      const input = el.querySelector<HTMLInputElement>(`input[type=${tipo}]`)!;
      input.value = valor;
      input.dispatchEvent(new Event('input'));
    };
    preencher('email', email);
    preencher('password', senha);
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    return { fixture, el, http: TestBed.inject(HttpTestingController) };
  }

  it('guarda o usuário após o login', async () => {
    const { http } = await enviar('ana@example.com', 'segredo');
    const req = http.expectOne(url);
    expect(req.request.body).toEqual({ email: 'ana@example.com', senha: 'segredo' });
    req.flush({ id: 1, nome: 'Ana', email: 'ana@example.com', papel: 'USUARIO' });
    expect(TestBed.inject(AuthService).usuario()?.nome).toBe('Ana');
  });

  it('mostra erro quando as credenciais são recusadas', async () => {
    const { fixture, el, http } = await enviar('ana@example.com', 'errada');
    http.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('E-mail ou senha incorretos');
    expect(TestBed.inject(AuthService).usuario()).toBeNull();
  });

  it('não chama a API com formulário inválido', async () => {
    const { http } = await enviar('invalido', '');
    http.expectNone(url);
  });
});
