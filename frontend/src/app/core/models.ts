export interface NoEstado {
  nodeId: string;
  nome: string | null;
  porta: number | null;
  vivo: boolean;
  estadoCompleto: boolean;
  producaoKwh: number;
  consumoKwh: number;
  qtdExcedentekwh: number;
  qtdDeficitKwh: number;
  deficitPorPrioridade: Record<string, number>;
  energiaDisponivelBatKwh: number;
  espacoDisponivelBatKwh: number;
  potenciaMaxCarga: number;
  potenciaMaxDescarga: number;
  cargaNecessariaKwh: number;
  descargaNecessariaKwh: number;
  ultimoSinal: string | null;
}

export interface ResultadoNode {
  nodeId: string;
  nomeNode: string;
  prioridade: number;
  pedidoKwh: number;
  satisfeitoKwh: number;
  naoSatisfeitoKwh: number;
  deOutrosNodesKwh: number;
  daBateriaKwh: number;
  daCentralKwh: number;
  pedidoCentralPendente: boolean;
}

export interface Transferencia {
  origem: string;
  destino: string;
  tipo: string;
  kwh: number;
  kw: number;
  nomeNodeOrigem: string;
  nomeNodeDestino: string;
}

export interface ResultadoGlobal {
  resultados: ResultadoNode[];
  transferencias: Transferencia[];
  totalSatisfeito: number;
  totalNaoSatisfeito: number;
  totalPedidoCentral: number;
  totalCarregado: number;
  excedenteSobrante: number;
  calculadoEm: string | null;
}


export interface NodeInfo {
  nodeId: string;
  nomeNode: string;
  porta: number;
  updatedAt: string;
}

export interface AlocacaoHistorico {
  id: string;
  timestamp: string;
  totalSatisfeitoKwh: number;
  totalNaoSatisfeitoKwh: number;
  totalPedidoCentralKwh: number;
  totalCarregadoKwh: number;
  excedenteSobranteKwh: number;
  resultadosPorNode: ResultadoNode[];
  transferencias: Transferencia[];
}

export interface Balanco {
  nodeId: string;
  producaoKwh: number;
  consumoKwh: number;
  balanco: number;
  situacaoEnergetica: string;
  qtdExcedentekwh: number;
  qtdDeficitKwh: number;
  deficitPorPrioridade: Record<string, number>;
  energiaDisponivelBatKwh: number;
  espacoDisponivelBatKwh: number;
  potenciaMaxCargaKw: number;
  potenciaMaxDescargaKw: number;
  cargaNecessariaKwh: number;
  descargaNecessariaKwh: number;
}

export interface Consumo {
  id: string; nodeId: string; nome: string; potencia: number; estado: string;
  prioridade: number; perfilUtilInicio: string | null; perfilUtilFim: string | null;
}
export interface Producao {
  id: string; nodeId: string; nome: string; capacidade: number; prodAtual: number;
  perfilInicio: string | null; perfilFim: string | null; estado: string;
}
export interface Bateria {
  id: string; nodeId: string; nome: string, capMax: number; energArmazenada: number;
  reservMin: number; limCarga: number; limDescarga: number; estado: string;
}
export interface TodosDispositivos {
  consumoDevices: Consumo[];
  producaoDevices: Producao[];
  storageDevices: Bateria[];
}

export interface Central {
  id: string; capProd: number; capStorage: number; prodAtual: number;
  energiaArmaz: number; reservaMin: number; limitFornecimento: number;
}

export type TipoDispositivo = 'consumo' | 'producao' | 'storage';

/** Estados aceites pelo backend em cada tipo (PATCH /estado/{id}). */
export const ESTADOS: Record<TipoDispositivo, string[]> = {
  consumo: ['LIGADO', 'DESLIGADO', 'ACTIVO', 'INDISPONIVEL'],
  producao: ['ACTIVO', 'INACTIVO', 'DISPONIVEL', 'INDISPONIVEL'],
  storage: ['ACTIVO', 'INACTIVO'],
};