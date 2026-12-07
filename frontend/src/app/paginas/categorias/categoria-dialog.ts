import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { mensagemDeErro } from '../../comum/erro';
import { Categoria, FinanceiroApi, Tipo } from '../../financeiro/financeiro.api';

@Component({
  imports: [
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
    ReactiveFormsModule,
  ],
  selector: 'app-categoria-dialog',
  template: `
    <h2 mat-dialog-title>{{ categoria ? 'Editar categoria' : 'Nova categoria' }}</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <mat-form-field appearance="outline">
          <mat-label>Nome</mat-label>
          <input matInput formControlName="nome" maxlength="60" />
          <mat-error>Informe o nome.</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Tipo</mat-label>
          <mat-select formControlName="tipo">
            <mat-option value="DESPESA">Despesa</mat-option>
            <mat-option value="RECEITA">Receita</mat-option>
          </mat-select>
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
export class CategoriaDialog {
  private readonly api = inject(FinanceiroApi);
  private readonly ref = inject<MatDialogRef<CategoriaDialog, Categoria>>(MatDialogRef);
  protected readonly categoria = inject<Categoria | null>(MAT_DIALOG_DATA);

  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: [this.categoria?.nome ?? '', [Validators.required, Validators.pattern(/\S/)]],
    tipo: [this.categoria?.tipo ?? ('DESPESA' as Tipo), Validators.required],
  });
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.api.salvarCategoria(this.form.getRawValue(), this.categoria?.id).subscribe({
      next: (categoria) => this.ref.close(categoria),
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
