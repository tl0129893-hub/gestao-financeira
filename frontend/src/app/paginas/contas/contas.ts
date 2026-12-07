import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { Exclusao } from '../../financeiro/exclusao';
import { Conta, URLS } from '../../financeiro/financeiro.api';
import { ContaDialog } from './conta-dialog';

@Component({
  imports: [CurrencyPipe, MatButton],
  selector: 'app-contas',
  templateUrl: './contas.html',
})
export class Contas {
  private readonly dialog = inject(MatDialog);
  private readonly exclusao = inject(Exclusao);

  protected readonly contas = httpResource<Conta[]>(() => URLS.contas);

  protected editar(conta: Conta | null): void {
    this.dialog
      .open<ContaDialog, Conta | null, Conta>(ContaDialog, { data: conta })
      .afterClosed()
      .subscribe((salva) => salva && this.contas.reload());
  }

  protected excluir(conta: Conta): void {
    this.exclusao.excluir('contas', conta.id, conta.nome, () => this.contas.reload());
  }
}
