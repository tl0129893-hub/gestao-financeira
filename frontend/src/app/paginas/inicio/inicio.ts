import { CurrencyPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { mesAtual } from '../../comum/mes';
import { SeletorMes } from '../../comum/seletor-mes';
import { AuthService } from '../../core/auth.service';
import { Conta, Resumo, URLS } from '../../financeiro/financeiro.api';

@Component({
  imports: [CurrencyPipe, RouterLink, SeletorMes],
  selector: 'app-inicio',
  styleUrl: './inicio.scss',
  templateUrl: './inicio.html',
})
export class Inicio {
  protected readonly usuario = inject(AuthService).usuario;
  protected readonly mes = signal(mesAtual());
  protected readonly resumo = httpResource<Resumo>(() => ({
    url: URLS.resumo,
    params: { mes: this.mes() },
  }));
  protected readonly contas = httpResource<Conta[]>(() => URLS.contas);
}
