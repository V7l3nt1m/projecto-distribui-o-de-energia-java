import { Injectable, inject, signal } from '@angular/core';
import { catchError, exhaustMap, filter, forkJoin, of, tap, timer } from 'rxjs';
import { ApiService } from './api.service';
import { CFG } from './config';
import { ErroApi, paraErro } from './erro';
import { NodeInfo, NoEstado, ResultadoGlobal } from './models';

/** Fonte única do que vem do coordinator e da central (nós, alocação, energia). Faz polling. */
@Injectable({ providedIn: 'root' })
export class RedeStore {
  private api = inject(ApiService);

  readonly nos = signal<NoEstado[]>([]);
  readonly alocacao = signal<ResultadoGlobal | null>(null);
  readonly centralEnergia = signal<number | null>(null);
  readonly erro = signal<ErroApi | null>(null);
  readonly auto = signal(true);
  readonly actualizadoEm = signal<Date | null>(null);

  constructor() {
    timer(0, CFG.pollMs).pipe(
      filter(() => this.auto()),
      exhaustMap(() => this.carregar$()),   // não empilha pedidos se o anterior ainda não acabou
    ).subscribe();
  }

  actualizar() { this.carregar$().subscribe(); }

  private carregar$() {
    return forkJoin({
      nos: this.api.nos().pipe(catchError(e => { this.erro.set(paraErro(e, 'Coordinator')); return of(null); })),
      alocacao: this.api.alocacao().pipe(catchError(() => of(null))),
      energia: this.api.centralEnergia().pipe(catchError(() => of(null))),
    }).pipe(tap(r => {
      if (r.nos) { this.nos.set(r.nos); this.erro.set(null); }
      if (r.alocacao) this.alocacao.set(r.alocacao);
      this.centralEnergia.set(r.energia ? r.energia.energiaDisponivel : null);
      this.actualizadoEm.set(new Date());
    }));
  }
}