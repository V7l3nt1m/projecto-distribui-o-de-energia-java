import { Routes } from '@angular/router';
import { VisaoGeral } from './components/visao-geral/visao-geral';
import { Topologia } from './components/topologia/topologia';
import { EventosKafka } from './components/eventos-kafka/eventos-kafka';
import { CentralEnergetica } from './components/central-energetica/central-energetica';
import { ConsumerNodes } from './components/consumer-nodes/consumer-nodes';


export const routes: Routes = [
    {path: '',component: VisaoGeral},
    {path: 'topologia', component: Topologia},
    {path: 'eventos', component: EventosKafka},
    {path: 'central', component: CentralEnergetica},
    {path: 'nodes', component: ConsumerNodes},
    {path: '**', redirectTo: ''} //rota coring


];
