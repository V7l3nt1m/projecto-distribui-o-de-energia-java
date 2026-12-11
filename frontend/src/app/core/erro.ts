import { HttpErrorResponse } from '@angular/common/http';

export interface ErroApi {
  origem: string;
  status: number;
  titulo: string;
  detalhe: string;
  campos: Record<string, string>;
}

/** Converte qualquer erro HTTP (ProblemDetail do Spring) numa estrutura simples para mostrar. */
export function paraErro(e: unknown, origem = ''): ErroApi {
  if (!(e instanceof HttpErrorResponse)) {
    return { origem, status: -1, titulo: 'Erro', detalhe: String(e), campos: {} };
  }
  if (e.status === 0) {
    return {
      origem, status: 0, titulo: 'Sem resposta',
      detalhe: 'Serviço inacessível (parado, porta errada ou bloqueado por CORS).', campos: {},
    };
  }
  const corpo: Record<string, unknown> = e.error && typeof e.error === 'object' ? e.error : {};
  const campos = (corpo['errors'] ?? corpo['campos'] ?? {}) as Record<string, string>;
  return {
    origem,
    status: e.status,
    titulo: String(corpo['title'] ?? e.statusText ?? 'Erro'),
    detalhe: String(corpo['detail'] ?? (typeof e.error === 'string' ? e.error : '') ?? ''),
    campos,
  };
}