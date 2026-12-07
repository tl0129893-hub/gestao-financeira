import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { mensagemDeErro } from '../../comum/erro';
import { Usuario } from '../../core/auth.service';
import { UsuariosApi } from '../../core/usuarios.api';

@Component({
  imports: [
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
    ReactiveFormsModule,
  ],
  selector: 'app-novo-usuario-dialog',
  template: `
    <h2 mat-dialog-title>Novo usuário</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <mat-form-field appearance="outline">
          <mat-label>Nome</mat-label>
          <input matInput formControlName="nome" maxlength="100" autocomplete="off" />
          <mat-error>Informe o nome.</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>E-mail</mat-label>
          <input matInput type="email" formControlName="email" maxlength="255" autocomplete="off" />
          <mat-error>Informe um e-mail válido.</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Perfil</mat-label>
          <mat-select formControlName="papel">
            <mat-option value="USUARIO">Usuário</mat-option>
            <mat-option value="ADMIN">Administrador</mat-option>
          </mat-select>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Senha provisória</mat-label>
          <input matInput type="password" formControlName="senha" autocomplete="new-password" />
          <mat-hint>Será trocada no primeiro acesso.</mat-hint>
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
export class NovoUsuarioDialog {
  private readonly api = inject(UsuariosApi);
  private readonly ref = inject<MatDialogRef<NovoUsuarioDialog, Usuario>>(MatDialogRef);

  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: ['', [Validators.required, Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.email]],
    papel: ['USUARIO' as Usuario['papel'], Validators.required],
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
    this.api.criar(this.form.getRawValue()).subscribe({
      next: (usuario) => this.ref.close(usuario),
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
