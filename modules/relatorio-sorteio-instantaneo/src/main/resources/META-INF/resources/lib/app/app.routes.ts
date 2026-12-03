import { Routes } from '@angular/router';
import { CampanhaDetalhesComponent } from './components/campanha-detalhes/campanha-detalhes.component';
import { RelatorioConsultaComponent } from './components/relatorio-consulta/relatorio-consulta.component';

export const appRoutes: Routes = [
	{
		path: '',
		component: RelatorioConsultaComponent
	},
	{
		path: 'detalhes',
		component: CampanhaDetalhesComponent
	},
	{
		path: '**',
		redirectTo: ''
	}
];
