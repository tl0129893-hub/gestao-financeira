import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { mensagemDeErro } from '../../comum/erro';
import { Conta, DadosConta, FinanceiroApi } from '../../financeiro/financeiro.api';

@Component({
  imports: [MatButton, MatDialogModule, MatFormFieldModule, MatInput, ReactiveFormsModule],
  selector: 'app-conta-dialog',
  template: `
    <h2 mat-dialog-title>{{ conta ? 'Editar conta' : 'Nova conta' }}</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <mat-form-field appearance="outline">
          <mat-label>Nome</mat-label>
          <input matInput formControlName="nome" maxlength="60" />
          <mat-error>Informe o nome.</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Saldo inicial</mat-label>
          <span matTextPrefix>R$&nbsp;</span>
          <input matInput type="number" step="0.01" formControlName="saldoInicial" />
          <mat-error>Informe um valor com até duas casas decimais.</mat-error>
        </mat-form-field>
        @if (erro()) {
          <p class="erro" role="alert">{{ erro() }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancelar</button>
        <button matButton="filled" type="submit" [disabled]="enviando()">Salvar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class ContaDialog {
  private readonly api = inject(FinanceiroApi);
  private readonly ref = inject<MatDialogRef<ContaDialog, Conta>>(MatDialogRef);
  protected readonly conta = inject<Conta | null>(MAT_DIALOG_DATA);

  protected readonly form = inject(FormBuilder).group({
    nome: [this.conta?.nome ?? '', [Validators.required, Validators.pattern(/\S/)]],
    saldoInicial: [
      this.conta?.saldoInicial ?? 0,
      [Validators.required, Validators.pattern(/^-?\d{1,11}(\.\d{1,2})?$/)],
    ],
  });
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.api.salvarConta(this.form.getRawValue() as DadosConta, this.conta?.id).subscribe({
      next: (conta) => this.ref.close(conta),
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
