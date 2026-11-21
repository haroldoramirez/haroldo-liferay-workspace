import { Component } from '@angular/core';
import { CadastroFormComponent } from './components/cadastro-form/cadastro-form.component';

@Component({
	selector: 'app-start-portlet',
	standalone: true,
	imports: [CadastroFormComponent],
	template: `
		<div class="portlet-body">
			<app-cadastro-form></app-cadastro-form>
		</div>
	`
})
export class AppComponent {}
