import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

@Component({
	selector: 'app-mapa-biogas',
	standalone: true,
	imports: [RouterOutlet],
	template: `
		<div class="portlet-body">
			<router-outlet></router-outlet>
		</div>
	`
})
export class AppComponent {}
