import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { filter, switchMap } from 'rxjs';
import { Confirmar } from '../comum/confirmar';
import { mensagemDeErro } from '../comum/erro';
import { FinanceiroApi } from './financeiro.api';

/** Pede confirmação, exclui e avisa se a API recusar. */
@Injectable({ providedIn: 'root' })
export class Exclusao {
  private readonly api = inject(FinanceiroApi);
  private readonly dialog = inject(MatDialog);
  private readonly avisos = inject(MatSnackBar);

  excluir(
    recurso: Parameters<FinanceiroApi['excluir']>[0],
    id: number,
    nome: string,
    aoExcluir: () => void,
  ): void {
    this.dialog
      .open(Confirmar, { data: nome })
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.excluir(recurso, id)),
      )
      .subscribe({
        next: aoExcluir,
        error: (erro: HttpErrorResponse) =>
          this.avisos.open(mensagemDeErro(erro), 'Fechar', { duration: 8000 }),
      });
  }
}
