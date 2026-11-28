import { Routes } from '@angular/router';
import { MapaBiogasComponent } from './components/mapa-biogas/mapa-biogas.component';

export const appRoutes: Routes = [
	{
		path: '',
		component: MapaBiogasComponent
	},
	{
		path: '**',
		redirectTo: ''
	}
];
