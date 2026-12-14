import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { ResultadoGlobal } from '../../core/models';

const TIPOS: Record<string, string> = {
  NODE_PARA_NODE: 'Nó → Nó',
  NODE_PARA_BATERIA: 'Nó → Bateria',
  BATERIA_PARA_NODE: 'Bateria → Nó',
  CENTRAL_PARA_NODE: 'Central → Nó',
};

@Component({
  selector: 'app-alocacao',
  imports: [DecimalPipe, DatePipe],
  templateUrl: './alocacao.html',
})
export class AlocacaoComponent {
  readonly dados = input<ResultadoGlobal | null>(null);
  /** Se indicado, as tabelas mostram só as linhas que envolvem este nó (os totais continuam a ser da rede). */
  readonly nodeId = input<string | null>(null);
  

  protected readonly resultados = computed(() => {
    const d = this.dados(), id = this.nodeId();
    return d ? d.resultados.filter(r => !id || r.nodeId === id) : [];
  });

  protected readonly transferencias = computed(() => {
    const d = this.dados(), id = this.nodeId();
    return d ? d.transferencias.filter(t => !id || t.origem === id || t.destino === id) : [];
  });

  protected tipo(t: string): string { return TIPOS[t] ?? t; }
}