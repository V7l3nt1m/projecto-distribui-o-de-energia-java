import { KeyValuePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { ErroApi } from '../../core/erro';

@Component({
  selector: 'app-alerta',
  imports: [KeyValuePipe],
  templateUrl: './alerta.html',
})
export class AlertaComponent {
  readonly erro = input<ErroApi | null>(null);
  readonly info = input<string | null>(null);
}