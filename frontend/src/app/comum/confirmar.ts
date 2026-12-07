import { Component, inject } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';

@Component({
  imports: [MatButton, MatDialogModule],
  selector: 'app-confirmar',
  template: `
    <h2 mat-dialog-title>Excluir “{{ nome }}”?</h2>
    <mat-dialog-content>Esta ação não pode ser desfeita.</mat-dialog-content>
    <mat-dialog-actions align="end">
      <button matButton type="button" mat-dialog-close>Cancelar</button>
      <button matButton="filled" type="button" [mat-dialog-close]="true">Excluir</button>
    </mat-dialog-actions>
  `,
})
export class Confirmar {
  protected readonly nome = inject<string>(MAT_DIALOG_DATA);
}
