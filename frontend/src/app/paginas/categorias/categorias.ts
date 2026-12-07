import { httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { Exclusao } from '../../financeiro/exclusao';
import { Categoria, URLS } from '../../financeiro/financeiro.api';
import { CategoriaDialog } from './categoria-dialog';

@Component({
  imports: [MatButton],
  selector: 'app-categorias',
  templateUrl: './categorias.html',
})
export class Categorias {
  private readonly dialog = inject(MatDialog);
  private readonly exclusao = inject(Exclusao);

  protected readonly categorias = httpResource<Categoria[]>(() => URLS.categorias);

  protected editar(categoria: Categoria | null): void {
    this.dialog
      .open<CategoriaDialog, Categoria | null, Categoria>(CategoriaDialog, { data: categoria })
      .afterClosed()
      .subscribe((salva) => salva && this.categorias.reload());
  }

  protected excluir(categoria: Categoria): void {
    this.exclusao.excluir('categorias', categoria.id, categoria.nome, () =>
      this.categorias.reload(),
    );
  }
}
