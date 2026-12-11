import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { CFG } from './core/config';
import { RedeStore } from './core/rede.store';
import { AlertaComponent } from './shared/alerta/alerta';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe, AlertaComponent],
  templateUrl: './app.html',
})
export class App {
  protected readonly store = inject(RedeStore);
  protected readonly pollMs = CFG.pollMs;

  protected alternarAuto(ev: Event) {
    this.store.auto.set((ev.target as HTMLInputElement).checked);
  }
}