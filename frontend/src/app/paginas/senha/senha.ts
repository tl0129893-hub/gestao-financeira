import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { mensagemDeErro } from '../../comum/erro';
import { AuthService } from '../../core/auth.service';

@Component({
  imports: [MatButton, MatFormFieldModule, MatInput, ReactiveFormsModule],
  selector: 'app-senha',
  styleUrl: './senha.scss',
  templateUrl: './senha.html',
})
export class Senha {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly avisos = inject(MatSnackBar);

  protected readonly usuario = this.auth.usuario;
  protected readonly form = inject(NonNullableFormBuilder).group({
    senhaAtual: ['', [Validators.required, Validators.maxLength(72)]],
    novaSenha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    confirmacao: ['', Validators.required],
  });
  protected readonly enviando = signal(false);
  protected readonly erro = signal('');

  protected salvar(): void {
    if (this.form.invalid || this.enviando()) {
      return;
    }
    const { senhaAtual, novaSenha, confirmacao } = this.form.getRawValue();
    if (novaSenha !== confirmacao) {
      this.erro.set('A confirmação não é igual à nova senha.');
      return;
    }
    this.enviando.set(true);
    this.erro.set('');
    this.auth.trocarSenha(senhaAtual, novaSenha).subscribe({
      next: () => {
        this.avisos.open('Senha alterada.', 'Fechar', { duration: 5000 });
        void this.router.navigateByUrl('/');
      },
      error: (erro: HttpErrorResponse) => {
        this.enviando.set(false);
        if (erro.status === 401) {
          this.auth.encerrarSessaoLocal();
          void this.router.navigateByUrl('/login');
          return;
        }
        this.erro.set(mensagemDeErro(erro));
      },
    });
  }
}
