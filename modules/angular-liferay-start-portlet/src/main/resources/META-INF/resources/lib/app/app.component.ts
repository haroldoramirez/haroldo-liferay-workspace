import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
	selector: 'app-start-portlet',
	standalone: true,
	imports: [CommonModule, FormsModule],
	template: `
		<div class="portlet-body">
			<h2>Angular 21 (Zoneless) rodando no Liferay 7.4!</h2>
		</div>
	`
})
export class AppComponent {}