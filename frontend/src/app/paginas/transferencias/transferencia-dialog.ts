import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { mensagemDeErro } from '../../comum/erro';
import {
  Conta,
  DadosTransferencia,
  FinanceiroApi,
  Transferencia,
} from '../../financeiro/financeiro.api';

export interface TransferenciaDialogData {
  contas: Conta[];
  dataInicial: string;
}

@Component({
  imports: [
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
    ReactiveFormsModule,
  ],
  selector: 'app-transferencia-dialog',
  templateUrl: './transferencia-dialog.html',
})
export class TransferenciaDialog {
  private readonly api = inject(FinanceiroApi);
  private readonly ref = inject<MatDialogRef<TransferenciaDialog, Transferencia>>(MatDialogRef);
  protected readonly dados = inject<TransferenciaDialogData>(MAT_DIALOG_DATA);

  protected readonly form = inject(FormBuilder).group({
    origemId: [null as number | null, Validators.required],
    destinoId: [null as number | null, Validators.required],
    valor: [
      null as number | null,
      [Validators.required, Validators.min(0.01), Validators.pattern(/^\d{1,11}(\.\d{1,2})?$/)],
    ],
    data: [this.dados.dataInicial, Validators.required],
  });
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.api.transferir(this.form.getRawValue() as DadosTransferencia).subscribe({
      next: (transferencia) => this.ref.close(transferencia),
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
