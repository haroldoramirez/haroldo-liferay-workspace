import { Routes } from '@angular/router';
import { DetalhesJvmComponent } from './components/detalhes-jvm/detalhes-jvm.component';
import { PainelMonitoramentoComponent } from './components/painel-monitoramento/painel-monitoramento.component';

export const appRoutes: Routes = [
	{
		path: '',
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
