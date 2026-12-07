/** Data local no formato da API. toISOString() usaria UTC e trocaria o dia à noite. */
export function dataIso(data = new Date()): string {
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${data.getFullYear()}-${mes}-${dia}`;
}

/** Mês atual, AAAA-MM. */
export function mesAtual(): string {
  return dataIso().slice(0, 7);
}

export function somarMeses(mes: string, quantidade: number): string {
  const [ano, numero] = mes.split('-').map(Number);
  return dataIso(new Date(ano, numero - 1 + quantidade, 1)).slice(0, 7);
}
