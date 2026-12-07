import { HttpErrorResponse } from '@angular/common/http';

/** Mensagem enviada pela API ou, na falta dela, um texto genérico. */
export function mensagemDeErro(erro: HttpErrorResponse): string {
  return erro.error?.mensagem ?? 'Não foi possível concluir. Tente novamente.';
}
