import { DecimalPipe, KeyValuePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { EMPTY, Observable, catchError, exhaustMap, filter, forkJoin, of, switchMap, tap, timer } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { CFG, urlDoNo } from '../../core/config';
import { ErroApi, paraErro } from '../../core/erro';
import { Balanco, Bateria, Consumo, ESTADOS, Producao, TipoDispositivo, TodosDispositivos, NodeInfo } from '../../core/models';
import { RedeStore } from '../../core/rede.store';
import { AlertaComponent } from '../../shared/alerta/alerta';
import { AlocacaoComponent } from '../../shared/alocacao/alocacao';

/** O input type=time devolve "HH:mm" ou "HH:mm:ss"; o backend (LocalTime) recebe "HH:mm:ss". Vazio = sem perfil. */
function hora(v: string | null): string | null {
  if (!v) return null;
  return v.length === 5 ? v + ':00' : v;
}

const novoConsumo = () => ({
  nome: '', potencia: null as number | null, prioridade: null as number | null, inicio: '', fim: '',
});
const novaProducao = () => ({
  nome: '',
  capacidade: null as number | null,
  prodAtual: null as number | null,  // ← NOVO
  inicio: '',
  fim: '',
});
const novaBateria = () => ({
  nome:'', capMax: null as number | null, energArmazenada: null as number | null, reservMin: null as number | null,
  limCarga: null as number | null, limDescarga: null as number | null,
});

@Component({
  selector: 'app-no',
  imports: [FormsModule, DecimalPipe, KeyValuePipe, AlertaComponent, AlocacaoComponent],
  templateUrl: './no.html',
})
export class NoPage {
  /** Vem do caminho /nos/:nodeId (withComponentInputBinding). */
  readonly nodeId = input.required<string>();

  protected readonly store = inject(RedeStore);
  private api = inject(ApiService);

  protected readonly no = computed(() => this.store.nos().find(n => n.nodeId === this.nodeId()) ?? null);
  /** http://localhost:<porta>, a porta vem do coordinator. */
  protected readonly base = computed(() => {
    const p = this.no()?.porta;
    return p ? urlDoNo(p) : null;
  });

  protected readonly status = signal<string | null>(null);
  protected readonly balanco = signal<Balanco | null>(null);
  protected readonly disp = signal<TodosDispositivos | null>(null);
  protected readonly erroNo = signal<ErroApi | null>(null);   // nó inacessível
  protected readonly erro = signal<ErroApi | null>(null);     // erro de uma acção (validação, 404...)
  protected readonly info = signal<string | null>(null);
  protected readonly estados = ESTADOS;
  protected readonly aba = signal<TipoDispositivo>('consumo');
  protected readonly nodeInfo = signal<NodeInfo | null>(null);   // "info" já é a mensagem de sucesso

  // formulários (objectos simples ligados por ngModel) + id em edição
  protected fc = novoConsumo();  protected editC: string | null = null;
  protected fp = novaProducao(); protected editP: string | null = null;
  protected fb = novaBateria();  protected editB: string | null = null;

  constructor() {
    toObservable(this.base).pipe(
      switchMap(base => {
        this.status.set(null); this.balanco.set(null); this.disp.set(null); this.erroNo.set(null);
        return base
          ? timer(0, CFG.pollMs).pipe(filter(() => this.store.auto()), exhaustMap(() => this.carregar$(base)))
          : EMPTY;
      }),
      takeUntilDestroyed(),
    ).subscribe();
  }

  private carregar$(base: string) {
    return forkJoin({
      status: this.api.noStatus(base).pipe(catchError(() => of(null))),
      balanco: this.api.noBalanco(base).pipe(catchError(() => of(null))),
      nodeInfo: this.api.nodeInfo(base).pipe(catchError(() => of(null))),
      disp: this.api.noTodos(base).pipe(catchError(e => { this.erroNo.set(paraErro(e, this.nodeId())); return of(null); })),
    }).pipe(tap(r => {
      this.status.set(r.status);
      if (r.nodeInfo) this.nodeInfo.set(r.nodeInfo);
      if (r.balanco) this.balanco.set(r.balanco);
      if (r.disp) { this.disp.set(r.disp); this.erroNo.set(null); }
    }));
  }

  private correr(req: Observable<unknown>, msg: string, aposOk?: () => void) {
    req.subscribe({
      next: () => {
        this.erro.set(null); this.info.set(msg);
        aposOk?.();
        const b = this.base();
        if (b) this.carregar$(b).subscribe();   // refresca já, sem esperar pelo polling
        this.store.actualizar();
      },
      error: e => { this.info.set(null); this.erro.set(paraErro(e, this.nodeId())); },
    });
  }

  // ── consumo ──
  protected gravarConsumo() {
    const base = this.base(); if (!base) return;
    const f = this.fc, id = this.editC;
    const body = { nome: f.nome, potencia: f.potencia, prioridade: f.prioridade,
                   perfilUtilInicio: hora(f.inicio), perfilUtilFim: hora(f.fim) };
    this.correr(id ? this.api.actualizar(base, 'consumo', id, body) : this.api.criar(base, 'consumo', body),
      id ? 'Consumo actualizado (PUT)' : 'Consumo criado (POST)',
      () => { this.fc = novoConsumo(); this.editC = null; });
  }
  protected editarConsumo(d: Consumo) {
    this.editC = d.id;
    this.fc = { nome: d.nome, potencia: d.potencia, prioridade: d.prioridade,
                inicio: d.perfilUtilInicio ?? '', fim: d.perfilUtilFim ?? '' };
  }
  protected cancelarConsumo() { this.editC = null; this.fc = novoConsumo(); }

  // ── produção ──
  protected gravarProducao() {
    const base = this.base(); if (!base) return;
    const f = this.fp, id = this.editP;
    const body = { nome: f.nome, capacidade: f.capacidade,prodAtual: f.prodAtual ?? f.capacidade,
                   perfilInicio: hora(f.inicio), perfilFim: hora(f.fim) };
    this.correr(id ? this.api.actualizar(base, 'producao', id, body) : this.api.criar(base, 'producao', body),
      id ? 'Produção actualizada (PUT)' : 'Produção criada (POST)',
      () => { this.fp = novaProducao(); this.editP = null; });
  }
  protected editarProducao(d: Producao) {
    this.editP = d.id;
    this.fp = { nome: d.nome, capacidade: d.capacidade, prodAtual: d.prodAtual,
                inicio: d.perfilInicio ?? '', fim: d.perfilFim ?? '' };
  }
  protected cancelarProducao() { this.editP = null; this.fp = novaProducao(); }

  // ── bateria ──
protected gravarBateria() {
  const base = this.base(); if (!base) return;
  const body = { ...this.fb }, id = this.editB;
  this.correr(id ? this.api.actualizar(base, 'storage', id, body) : this.api.criar(base, 'storage', body),
    id ? 'Bateria actualizada (PUT)' : 'Bateria criada (POST)',
    () => { this.fb = novaBateria(); this.editB = null; });
}
  protected editarBateria(d: Bateria) {
    this.editB = d.id;
    this.fb = { nome: d.nome, capMax: d.capMax, energArmazenada: d.energArmazenada, reservMin: d.reservMin,
                limCarga: d.limCarga, limDescarga: d.limDescarga };
  }
  protected cancelarBateria() { this.editB = null; this.fb = novaBateria(); }

  // ── comuns ──
  protected remover(tipo: TipoDispositivo, id: string) {
    const base = this.base(); if (!base) return;
    this.correr(this.api.remover(base, tipo, id), 'Removido (DELETE 204)');
  }
  protected mudarEstado(tipo: TipoDispositivo, id: string, estado: string) {
    const base = this.base(); if (!base) return;
    this.correr(this.api.alterarEstado(base, tipo, id, estado), 'Estado alterado para ' + estado + ' (PATCH)');
  }
}