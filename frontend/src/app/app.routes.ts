import { Routes } from '@angular/router';
import { CentralPage } from './pages/central/central';
import { NoPage } from './pages/no/no';
import { RedePage } from './pages/rede/rede';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'rede' },
  { path: 'rede', component: RedePage },
  { path: 'central', component: CentralPage },
  { path: 'nos/:nodeId', component: NoPage },
  { path: '**', redirectTo: 'rede' },
];