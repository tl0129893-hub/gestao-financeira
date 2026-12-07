import { DatePipe } from '@angular/common';
import { Component, model } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { somarMeses } from './mes';

@Component({
  imports: [DatePipe, MatButton],
  selector: 'app-seletor-mes',
  template: `
    <button matButton type="button" aria-label="Mês anterior" (click)="mudar(-1)">‹</button>
    <span aria-live="polite">{{ mes() + '-01' | date: "MMMM 'de' y" }}</span>
    <button matButton type="button" aria-label="Próximo mês" (click)="mudar(1)">›</button>
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
    }
    span {
      min-width: 150px;
      text-align: center;
    }
  `,
})
export class SeletorMes {
  readonly mes = model.required<string>();

  protected mudar(quantidade: number): void {
    this.mes.update((mes) => somarMeses(mes, quantidade));
  }
}
