import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export type Tipo = 'RECEITA' | 'DESPESA';

export interface DadosConta {
  nome: string;
  saldoInicial: number;
}

export interface Conta extends DadosConta {
  id: number;
  saldo: number;
}

export interface DadosCategoria {
  nome: string;
  tipo: Tipo;
}

export interface Categoria extends DadosCategoria {
  id: number;
}

export interface DadosLancamento {
  descricao: string;
  valor: number;
  /** AAAA-MM-DD */
  data: string;
  contaId: number;
  categoriaId: number;
}

export interface Lancamento extends DadosLancamento {
  id: number;
  tipo: Tipo;
  contaNome: string;
  categoriaNome: string;
}

export interface DadosTransferencia {
  origemId: number;
  destinoId: number;
  valor: number;
  /** AAAA-MM-DD */
  data: string;
}

export interface Transferencia extends DadosTransferencia {
  id: number;
  origemNome: string;
  destinoNome: string;
}

export interface Resumo {
  receitas: number;
  despesas: number;
  resultado: number;
  saldoTotal: number;
}

/** Grupos para os campos de seleção; omite o tipo que não tem categorias. */
export function agruparPorTipo(categorias: Categoria[]) {
  return [
    { nome: 'Despesas', itens: categorias.filter((c) => c.tipo === 'DESPESA') },
    { nome: 'Receitas', itens: categorias.filter((c) => c.tipo === 'RECEITA') },
  ].filter((grupo) => grupo.itens.length);
}

export const URLS = {
  contas: `${environment.apiUrl}/contas`,
  categorias: `${environment.apiUrl}/categorias`,
  lancamentos: `${environment.apiUrl}/lancamentos`,
  transferencias: `${environment.apiUrl}/transferencias`,
  resumo: `${environment.apiUrl}/resumo`,
};

/** Gravações. As leituras usam httpResource diretamente nas páginas. */
@Injectable({ providedIn: 'root' })
export class FinanceiroApi {
  private readonly http = inject(HttpClient);

  salvarConta(dados: DadosConta, id?: number): Observable<Conta> {
    return this.salvar(URLS.contas, dados, id);
  }

  salvarCategoria(dados: DadosCategoria, id?: number): Observable<Categoria> {
    return this.salvar(URLS.categorias, dados, id);
  }

  salvarLancamento(dados: DadosLancamento, id?: number): Observable<Lancamento> {
    return this.salvar(URLS.lancamentos, dados, id);
  }

  transferir(dados: DadosTransferencia): Observable<Transferencia> {
    return this.http.post<Transferencia>(URLS.transferencias, dados);
  }

  excluir(recurso: Exclude<keyof typeof URLS, 'resumo'>, id: number): Observable<void> {
    return this.http.delete<void>(`${URLS[recurso]}/${id}`);
  }

  private salvar<T>(url: string, dados: object, id?: number): Observable<T> {
    return id === undefined
      ? this.http.post<T>(url, dados)
      : this.http.put<T>(`${url}/${id}`, dados);
  }
}
