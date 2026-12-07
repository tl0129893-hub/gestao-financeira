import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { catchError, Observable, of, tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  papel: 'ADMIN' | 'USUARIO';
  senhaProvisoria: boolean;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/auth`;
  private readonly _usuario = signal<Usuario | null>(null);

  readonly usuario = this._usuario.asReadonly();

  /** O JWT é HttpOnly, então só a API sabe se a sessão continua válida. */
  restaurarSessao(): Observable<Usuario | null> {
    return this.http.get<Usuario>(`${this.url}/me`).pipe(
      catchError(() => of(null)),
      tap((usuario) => this._usuario.set(usuario)),
    );
  }

  login(email: string, senha: string): Observable<Usuario> {
    return this.http
      .post<Usuario>(`${this.url}/login`, { email, senha })
      .pipe(tap((usuario) => this._usuario.set(usuario)));
  }

  trocarSenha(senhaAtual: string, novaSenha: string): Observable<Usuario> {
    return this.http
      .put<Usuario>(`${this.url}/senha`, { senhaAtual, novaSenha })
      .pipe(tap((usuario) => this._usuario.set(usuario)));
  }

  logout(): Observable<void> {
    return this.http
      .post<void>(`${this.url}/logout`, null)
      .pipe(tap(() => this.encerrarSessaoLocal()));
  }

  encerrarSessaoLocal(): void {
    this._usuario.set(null);
  }
}
