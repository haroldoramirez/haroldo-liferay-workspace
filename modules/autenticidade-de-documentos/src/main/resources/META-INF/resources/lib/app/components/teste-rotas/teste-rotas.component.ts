import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

@Component({
	selector: 'app-teste-rotas',
	standalone: true,
	templateUrl: './teste-rotas.component.html',
	styleUrl: './teste-rotas.component.css'
})
export class TesteRotasComponent implements OnInit {
	private readonly router = inject(Router);
	private readonly route = inject(ActivatedRoute);

	readonly rotaAtual = signal('');
	readonly origem = signal<string | null>(null);
	readonly urlNavegador = signal('');

	ngOnInit(): void {
		this.rotaAtual.set(this.router.url);
		this.origem.set(this.route.snapshot.queryParamMap.get('origem'));
		this.urlNavegador.set(window.location.href);
	}

	voltarParaCadastro(): void {
		this.router.navigate(['/']);
	}
}
