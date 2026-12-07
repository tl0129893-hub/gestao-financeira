import { Component, computed, effect, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatToolbar } from '@angular/material/toolbar';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  imports: [MatButton, MatToolbar, RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly usuario = this.auth.usuario;
  protected readonly erroAoSair = signal(false);

  protected readonly paginas = computed(() => {
    const usuario = this.usuario();
    if (!usuario || usuario.senhaProvisoria) {
      return [];
    }
    return [
      { rota: '/', nome: 'Início' },
      { rota: '/lancamentos', nome: 'Lançamentos' },
      { rota: '/transferencias', nome: 'Transferências' },
      { rota: '/contas', nome: 'Contas' },
      { rota: '/categorias', nome: 'Categorias' },
      ...(usuario.papel === 'ADMIN' ? [{ rota: '/usuarios', nome: 'Usuários' }] : []),
      { rota: '/senha', nome: 'Minha senha' },
    ];
  });

  constructor() {
    // Se a sessão expirar com um formulário aberto, ele não pode ficar sobre a tela de login.
    const dialog = inject(MatDialog);
    effect(() => {
      if (!this.usuario()) {
        dialog.closeAll();
      }
    });
  }

  protected sair(): void {
    this.erroAoSair.set(false);
    this.auth.logout().subscribe({
      next: () => void this.router.navigateByUrl('/login'),
      // Só a API apaga o cookie HttpOnly: se ela falhar, a sessão continua aberta.
      error: () => this.erroAoSair.set(true),
    });
  }
}
