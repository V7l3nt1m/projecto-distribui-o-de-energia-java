import { DecimalPipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EMPTY, catchError, exhaustMap, filter, timer } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { CFG } from '../../core/config';
import { ErroApi, paraErro } from '../../core/erro';
import { Central } from '../../core/models';
import { RedeStore } from '../../core/rede.store';
import { AlertaComponent } from '../../shared/alerta/alerta';

/** Valores do exemplo do plano de testes (T1). Edite à vontade: o backend é que valida. */
function formInicial() {
  return {
    capProd: 50 as number | null, capStorage: 100 as number | null, prodAtual: 20 as number | null,
    energiaArmaz: 80 as number | null, reservaMin: 20 as number | null, limitFornecimento: 30 as number | null,
  };
}

@Component({
  selector: 'app-central',
  imports: [FormsModule, DecimalPipe, AlertaComponent],
  templateUrl: './central.html',
})
export class CentralPage {
  private api = inject(ApiService);
  protected readonly store = inject(RedeStore);

  protected readonly central = signal<Central | null>(null);
  protected readonly lido = signal(false);                 // já houve resposta (200 ou 404)
  protected readonly status = signal<string | null>(null);
  protected readonly erroLeitura = signal<ErroApi | null>(null);
  protected readonly erro = signal<ErroApi | null>(null);
  protected readonly info = signal<string | null>(null);

  protected f = formInicial();

  constructor() {
    this.api.centralStatus().subscribe({ next: s => this.status.set(s), error: () => this.status.set(null) });

    timer(0, CFG.pollMs).pipe(
      filter(() => this.store.auto()),
      exhaustMap(() => this.api.central().pipe(catchError((e: unknown) => {
        if (e instanceof HttpErrorResponse && e.status === 404) {   // ainda não configurada: o backend responde 404 sem corpo
          this.central.set(null); this.erroLeitura.set(null); this.lido.set(true);
        } else {
          this.erroLeitura.set(paraErro(e, 'Central'));
        }
        return EMPTY;
      }))),
      takeUntilDestroyed(),
    ).subscribe(c => { this.central.set(c); this.erroLeitura.set(null); this.lido.set(true); });
  }

  /** POST: só funciona uma vez; a segunda devolve 409 (teste T1). */
  protected criar() {
    this.api.criarCentral(this.f).subscribe({
      next: c => { this.erro.set(null); this.central.set(c); this.info.set('Central criada (id ' + c.id + ')'); },
      error: e => { this.info.set(null); this.erro.set(paraErro(e, 'Central')); },
    });
  }

  protected actualizar() {
    const c = this.central();
    if (!c) return;
    this.api.actualizarCentral(c.id, this.f).subscribe({
      next: n => { this.erro.set(null); this.central.set(n); this.info.set('Central actualizada'); },
      error: e => { this.info.set(null); this.erro.set(paraErro(e, 'Central')); },
    });
  }

  protected copiarActuais() {
    const c = this.central();
    if (c) this.f = {
      capProd: c.capProd, capStorage: c.capStorage, prodAtual: c.prodAtual,
      energiaArmaz: c.energiaArmaz, reservaMin: c.reservaMin, limitFornecimento: c.limitFornecimento,
    };
  }
}