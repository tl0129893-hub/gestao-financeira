import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Usuario } from './auth.service';

export interface NovoUsuario {
  nome: string;
  email: string;
  papel: Usuario['papel'];
  senha: string;
}

export const URL_USUARIOS = `${environment.apiUrl}/usuarios`;

@Injectable({ providedIn: 'root' })
export class UsuariosApi {
  private readonly http = inject(HttpClient);

  criar(dados: NovoUsuario): Observable<Usuario> {
    return this.http.post<Usuario>(URL_USUARIOS, dados);
  }

  redefinirSenha(id: number, senha: string): Observable<void> {
    return this.http.put<void>(`${URL_USUARIOS}/${id}/senha`, { senha });
  }
}
