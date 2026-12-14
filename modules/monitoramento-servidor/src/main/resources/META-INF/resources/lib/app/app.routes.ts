import { Routes } from '@angular/router';
import { DetalhesJvmComponent } from './components/detalhes-jvm/detalhes-jvm.component';
import { PainelMonitoramentoComponent } from './components/painel-monitoramento/painel-monitoramento.component';
import { VisaoClusterComponent } from './components/visao-cluster/visao-cluster.component';

export const appRoutes: Routes = [
	{
		path: '',
		component: VisaoClusterComponent
	},
	{
		path: 'no',
		component: PainelMonitoramentoComponent
	},
	{
		path: 'detalhes',
		component: DetalhesJvmComponent
	},
	{
		path: '**',
		redirectTo: ''
	}
];
