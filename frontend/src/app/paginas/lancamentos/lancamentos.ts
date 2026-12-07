import { CurrencyPipe, DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { dataIso, mesAtual } from '../../comum/mes';
import { SeletorMes } from '../../comum/seletor-mes';
import { Exclusao } from '../../financeiro/exclusao';
import {
  agruparPorTipo,
  Categoria,
  Conta,
  Lancamento,
  URLS,
} from '../../financeiro/financeiro.api';
import { LancamentoDialog, LancamentoDialogData } from './lancamento-dialog';

@Component({
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButton,
    MatFormFieldModule,
    MatSelectModule,
    RouterLink,
    SeletorMes,
  ],
  selector: 'app-lancamentos',
  styleUrl: './lancamentos.scss',
  templateUrl: './lancamentos.html',
})
export class Lancamentos {
  private readonly dialog = inject(MatDialog);
  private readonly exclusao = inject(Exclusao);

  protected readonly mes = signal(mesAtual());
  /** Filtros opcionais; null mostra todos. */
  protected readonly contaId = signal<number | null>(null);
  protected readonly categoriaId = signal<number | null>(null);
  protected readonly filtrando = computed(
    () => this.contaId() !== null || this.categoriaId() !== null,
  );

  protected readonly lancamentos = httpResource<Lancamento[]>(() => ({
    url: URLS.lancamentos,
    params: {
      mes: this.mes(),
      ...(this.contaId() !== null && { contaId: this.contaId()! }),
      ...(this.categoriaId() !== null && { categoriaId: this.categoriaId()! }),
    },
  }));
  private readonly contas = httpResource<Conta[]>(() => URLS.contas);
  private readonly categorias = httpResource<Categoria[]>(() => URLS.categorias);

  protected readonly erro = computed(
    () => this.lancamentos.error() ?? this.contas.error() ?? this.categorias.error(),
  );
  /** Contas e categorias para o formulário; null enquanto carregam. */
  protected readonly opcoes = computed(() =>
    this.contas.hasValue() && this.categorias.hasValue()
      ? { contas: this.contas.value(), categorias: this.categorias.value() }
      : null,
  );
  protected readonly grupos = computed(() => agruparPorTipo(this.opcoes()?.categorias ?? []));
  protected readonly podeLancar = computed(() => {
    const opcoes = this.opcoes();
    return !!opcoes && opcoes.contas.length > 0 && opcoes.categorias.length > 0;
  });

  protected editar(lancamento: Lancamento | null): void {
    const opcoes = this.opcoes();
    if (!opcoes) {
      return;
    }
    const mes = this.mes();
    const dataInicial = mes === mesAtual() ? dataIso() : `${mes}-01`;
    this.dialog
      .open<LancamentoDialog, LancamentoDialogData, Lancamento>(LancamentoDialog, {
        data: { lancamento, dataInicial, ...opcoes },
      })
      .afterClosed()
      .subscribe((salvo) => {
        if (salvo) {
          this.mostrar(salvo);
        }
      });
  }

  protected limparFiltros(): void {
    this.contaId.set(null);
    this.categoriaId.set(null);
  }

  protected excluir(lancamento: Lancamento): void {
    this.exclusao.excluir('lancamentos', lancamento.id, lancamento.descricao, () =>
      this.lancamentos.reload(),
    );
  }

  /** Vai ao mês do lançamento salvo e remove os filtros que o esconderiam. */
  private mostrar(salvo: Lancamento): void {
    this.mes.set(salvo.data.slice(0, 7));
    this.contaId.update((id) => (id === salvo.contaId ? id : null));
    this.categoriaId.update((id) => (id === salvo.categoriaId ? id : null));
    this.lancamentos.reload();
  }
}
