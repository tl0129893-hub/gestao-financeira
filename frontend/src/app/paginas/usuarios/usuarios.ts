import { httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService, Usuario } from '../../core/auth.service';
import { URL_USUARIOS } from '../../core/usuarios.api';
import { NovoUsuarioDialog } from './novo-usuario-dialog';
import { RedefinirSenhaDialog } from './redefinir-senha-dialog';

@Component({
  imports: [MatButton],
  selector: 'app-usuarios',
  templateUrl: './usuarios.html',
})
export class Usuarios {
  private readonly dialog = inject(MatDialog);
  private readonly avisos = inject(MatSnackBar);

  protected readonly atual = inject(AuthService).usuario;
  protected readonly usuarios = httpResource<Usuario[]>(() => URL_USUARIOS);

  protected criar(): void {
    this.dialog
      .open<NovoUsuarioDialog, void, Usuario>(NovoUsuarioDialog)
      .afterClosed()
      .subscribe((criado) => criado && this.usuarios.reload());
  }

  protected redefinirSenha(usuario: Usuario): void {
    this.dialog
      .open<RedefinirSenhaDialog, Usuario, boolean>(RedefinirSenhaDialog, { data: usuario })
      .afterClosed()
      .subscribe((redefinida) => {
        if (redefinida) {
          this.avisos.open(`Senha de ${usuario.nome} redefinida.`, 'Fechar', { duration: 5000 });
          this.usuarios.reload();
        }
      });
  }
}
