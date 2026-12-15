import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { UsuarioAutenticadoComponent } from './components/usuario-autenticado/usuario-autenticado.component';

@Component({
	selector: 'app-start-portlet',
	standalone: true,
	imports: [RouterOutlet, UsuarioAutenticadoComponent],
	template: `
		<div class="portlet-body container-fluid py-3">
			<app-usuario-autenticado></app-usuario-autenticado>
			<router-outlet></router-outlet>
		</div>
	`
})
export class AppComponent {}
