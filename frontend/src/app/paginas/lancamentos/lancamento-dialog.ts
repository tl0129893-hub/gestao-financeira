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
  agruparPorTipo,
  Categoria,
  Conta,
  DadosLancamento,
  FinanceiroApi,
  Lancamento,
} from '../../financeiro/financeiro.api';

export interface LancamentoDialogData {
  lancamento: Lancamento | null;
  dataInicial: string;
  contas: Conta[];
  categorias: Categoria[];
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
  selector: 'app-lancamento-dialog',
  templateUrl: './lancamento-dialog.html',
})
export class LancamentoDialog {
  private readonly api = inject(FinanceiroApi);
  private readonly ref = inject<MatDialogRef<LancamentoDialog, Lancamento>>(MatDialogRef);
  protected readonly dados = inject<LancamentoDialogData>(MAT_DIALOG_DATA);

  protected readonly grupos = agruparPorTipo(this.dados.categorias);

  protected readonly form = this.criarForm();
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.api
      .salvarLancamento(this.form.getRawValue() as DadosLancamento, this.dados.lancamento?.id)
      .subscribe({
        next: (lancamento) => this.ref.close(lancamento),
        error: (erro: HttpErrorResponse) => {
          this.enviando.set(false);
          this.erro.set(mensagemDeErro(erro));
        },
      });
  }

  private criarForm() {
    const { lancamento, dataInicial, contas } = this.dados;
    const unicaConta = contas.length === 1 ? contas[0].id : null;
    return inject(FormBuilder).group({
      descricao: [lancamento?.descricao ?? '', [Validators.required, Validators.pattern(/\S/)]],
      valor: [
        lancamento?.valor ?? null,
        [Validators.required, Validators.min(0.01), Validators.pattern(/^\d{1,11}(\.\d{1,2})?$/)],
      ],
      data: [lancamento?.data ?? dataInicial, Validators.required],
      contaId: [lancamento?.contaId ?? unicaConta, Validators.required],
      categoriaId: [lancamento?.categoriaId ?? null, Validators.required],
    });
  }
}
