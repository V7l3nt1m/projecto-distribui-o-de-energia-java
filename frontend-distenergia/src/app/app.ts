import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Dashboard } from './components/dashboard/dashboard';
import { VisaoGeral } from './components/visao-geral/visao-geral';


@Component({
  imports: [RouterOutlet, Dashboard, VisaoGeral],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('frontend-distenergia');
}
