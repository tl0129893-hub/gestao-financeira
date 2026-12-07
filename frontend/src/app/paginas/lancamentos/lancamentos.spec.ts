import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { mesAtual } from '../../comum/mes';
import { URLS } from '../../financeiro/financeiro.api';
import { Lancamentos } from './lancamentos';

describe('Lancamentos', () => {
  it('envia os filtros escolhidos à API e permite limpá-los', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Lancamentos);
    const el = fixture.nativeElement as HTMLElement;

    /** Responde à busca pendente e devolve os parâmetros enviados. */
    const buscar = async () => {
      TestBed.tick();
      const req = http.expectOne((r) => r.url === URLS.lancamentos);
      req.flush([]);
      await fixture.whenStable();
      return Object.fromEntries(
        req.request.params.keys().map((k) => [k, req.request.params.get(k)]),
      );
    };
    const clicar = (raiz: ParentNode, seletor: string, texto: string) =>
      [...raiz.querySelectorAll<HTMLElement>(seletor)]
        .find((e) => e.textContent?.includes(texto))!
        .click();
    const filtrar = async (campo: string, opcao: string) => {
      const filtro = [...el.querySelectorAll('.filtros mat-form-field')].find((e) =>
        e.querySelector('mat-label')?.textContent?.includes(campo),
      )!;
      filtro.querySelector<HTMLElement>('.mat-mdc-select-trigger')!.click();
      await fixture.whenStable();
      clicar(document, 'mat-option', opcao);
    };

    TestBed.tick();
    http.expectOne(URLS.contas).flush([{ id: 7, nome: 'Banco', saldoInicial: 0, saldo: 0 }]);
    http.expectOne(URLS.categorias).flush([{ id: 9, nome: 'Mercado', tipo: 'DESPESA' }]);
    const mes = mesAtual();
    expect(await buscar()).toEqual({ mes });

    await filtrar('Categoria', 'Mercado');
    expect(await buscar()).toEqual({ mes, categoriaId: '9' });
    await filtrar('Conta', 'Banco');
    expect(await buscar()).toEqual({ mes, categoriaId: '9', contaId: '7' });
    expect(el.textContent).toContain('com esses filtros');

    clicar(el, 'button', 'Limpar filtros');
    expect(await buscar()).toEqual({ mes });
  });
});
