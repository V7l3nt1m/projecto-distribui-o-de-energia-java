import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { ErroApi, paraErro } from '../../core/erro';
import { AlocacaoHistorico, NoEstado } from '../../core/models';
import { RedeStore } from '../../core/rede.store';
import { AlertaComponent } from '../../shared/alerta/alerta';
import { AlocacaoComponent } from '../../shared/alocacao/alocacao';

@Component({
  selector: 'app-rede',
  imports: [RouterLink, DecimalPipe, DatePipe, AlertaComponent, AlocacaoComponent],
  templateUrl: './rede.html',
})
export class RedePage {
  protected readonly store = inject(RedeStore);
  private api = inject(ApiService);

  protected readonly erro = signal<ErroApi | null>(null);
  protected readonly info = signal<string | null>(null);
  protected readonly historico = signal<AlocacaoHistorico[] | null>(null);

  /** Totais da rede (só nós vivos). Calculados aqui a partir do que o store já tem: não precisa de mais pedidos. */
  protected readonly resumo = computed(() => {
    const todos = this.store.nos();
    const vivos = todos.filter(n => n.vivo);
    const soma = (f: (n: NoEstado) => number) => vivos.reduce((s, n) => s + (f(n) ?? 0), 0);
    return {
      vivos: vivos.length,
      total: todos.length,
      producao: soma(n => n.producaoKwh),
      consumo: soma(n => n.consumoKwh),
      excedente: soma(n => n.qtdExcedentekwh),
      deficit: soma(n => n.qtdDeficitKwh),
      bateria: soma(n => n.energiaDisponivelBatKwh),
      espaco: soma(n => n.espacoDisponivelBatKwh),
    };
  });

  protected recalcular() {
    this.api.recalcular().subscribe({
      next: () => { this.erro.set(null); this.info.set('Recálculo da alocação pedido.'); },
      error: e => { this.info.set(null); this.erro.set(paraErro(e, 'Coordinator')); },
    });
  }

  protected carregarHistorico() {
    this.api.historico().subscribe({
      next: h => { this.erro.set(null); this.historico.set(h); },
      error: e => this.erro.set(paraErro(e, 'Coordinator')),
    });
  }

  /** Produção − consumo do nó (= excedente − défice). */
  protected saldo(n: NoEstado): number {
    return (n.producaoKwh ?? 0) - (n.consumoKwh ?? 0);
  }

  /** Segundos desde o último sinal do nó (heartbeat de 5 s; morto aos 15 s). */
  protected idade(iso: string | null): string {
    return iso ? Math.max(0, Math.round((Date.now() - Date.parse(iso)) / 1000)) + ' s' : '—';
  }
}