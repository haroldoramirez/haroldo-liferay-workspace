import { Routes } from '@angular/router';
import { AutenticidadeDocumentosComponent } from './components/autenticidade-documentos/autenticidade-documentos.component';

export const appRoutes: Routes = [
	{
		path: '',
		component: AutenticidadeDocumentosComponent
	},
	{
		path: '**',
		redirectTo: ''
	}
];