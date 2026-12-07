import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { mensagemDeErro } from '../../comum/erro';
import { Usuario } from '../../core/auth.service';
import { UsuariosApi } from '../../core/usuarios.api';

@Component({
  imports: [MatButton, MatDialogModule, MatFormFieldModule, MatInput, ReactiveFormsModule],
  selector: 'app-redefinir-senha-dialog',
  template: `
    <h2 mat-dialog-title>Redefinir senha de {{ usuario.nome }}</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <mat-form-field appearance="outline">
          <mat-label>Senha provisória</mat-label>
          <input matInput type="password" formControlName="senha" autocomplete="new-password" />
          <mat-hint>Será trocada no próximo acesso.</mat-hint>
          <mat-error>Use de 8 a 72 caracteres.</mat-error>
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
export class RedefinirSenhaDialog {
  private readonly api = inject(UsuariosApi);
  private readonly ref = inject<MatDialogRef<RedefinirSenhaDialog, boolean>>(MatDialogRef);
  protected readonly usuario = inject<Usuario>(MAT_DIALOG_DATA);

  protected readonly form = inject(NonNullableFormBuilder).group({
    senha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.api.redefinirSenha(this.usuario.id, this.form.getRawValue().senha).subscribe({
      next: () => this.ref.close(true),
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
