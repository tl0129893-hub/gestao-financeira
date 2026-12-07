import { CurrencyPipe, DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { RouterLink } from '@angular/router';
import { dataIso, mesAtual } from '../../comum/mes';
import { SeletorMes } from '../../comum/seletor-mes';
import { Exclusao } from '../../financeiro/exclusao';
import { Conta, Transferencia, URLS } from '../../financeiro/financeiro.api';
import { TransferenciaDialog, TransferenciaDialogData } from './transferencia-dialog';

@Component({
  imports: [CurrencyPipe, DatePipe, MatButton, RouterLink, SeletorMes],
  selector: 'app-transferencias',
  templateUrl: './transferencias.html',
})
export class Transferencias {
  private readonly dialog = inject(MatDialog);
  private readonly exclusao = inject(Exclusao);

  protected readonly mes = signal(mesAtual());
  protected readonly transferencias = httpResource<Transferencia[]>(() => ({
    url: URLS.transferencias,
    params: { mes: this.mes() },
  }));
  private readonly recursoContas = httpResource<Conta[]>(() => URLS.contas);

  protected readonly erro = computed(
    () => this.transferencias.error() ?? this.recursoContas.error(),
  );
  /** null enquanto carregam. */
  protected readonly contas = computed(() =>
    this.recursoContas.hasValue() ? this.recursoContas.value() : null,
  );
  protected readonly podeTransferir = computed(() => (this.contas()?.length ?? 0) >= 2);

  protected criar(): void {
    const mes = this.mes();
    const dataInicial = mes === mesAtual() ? dataIso() : `${mes}-01`;
    this.dialog
      .open<TransferenciaDialog, TransferenciaDialogData, Transferencia>(TransferenciaDialog, {
        data: { contas: this.contas() ?? [], dataInicial },
      })
      .afterClosed()
      .subscribe((criada) => {
        if (criada) {
          this.mes.set(criada.data.slice(0, 7));
          this.transferencias.reload();
        }
      });
  }

  protected excluir(item: Transferencia): void {
    const nome = `${item.origemNome} → ${item.destinoNome}`;
    this.exclusao.excluir('transferencias', item.id, nome, () => this.transferencias.reload());
  }
}
