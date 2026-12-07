import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { URLS } from '../../financeiro/financeiro.api';
import { Inicio } from './inicio';

describe('Inicio', () => {
  it('mostra o saldo geral e o saldo de cada conta', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(Inicio);
    const http = TestBed.inject(HttpTestingController);
    TestBed.tick();
    http
      .expectOne((r) => r.url === URLS.resumo)
      .flush({ receitas: 0, despesas: 0, resultado: 0, saldoTotal: 350 });
    http.expectOne(URLS.contas).flush([
      { id: 1, nome: 'Banco', saldoInicial: 0, saldo: 300 },
      { id: 2, nome: 'Carteira', saldoInicial: 0, saldo: 50 },
    ]);
    await fixture.whenStable();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('dl')?.textContent).toContain('350.00');
    const linhas = [...el.querySelectorAll('tbody tr')].map((l) => l.textContent);
    expect(linhas[0]).toMatch(/Banco.*300\.00/);
    expect(linhas[1]).toMatch(/Carteira.*50\.00/);
  });
});
