import { Routes } from '@angular/router';
import { CadastroFormComponent } from './components/cadastro-form/cadastro-form.component';
import { TesteRotasComponent } from './components/teste-rotas/teste-rotas.component';

export const appRoutes: Routes = [
	{
		path: '',
		component: CadastroFormComponent
	},
	{
		path: 'teste-rotas',
		component: TesteRotasComponent
	},
	{
		path: '**',
		redirectTo: ''
	}
];
