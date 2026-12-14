import { Component, computed, inject } from '@angular/core';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';

@Component({
	selector: 'app-usuario-autenticado',
	standalone: true,
	templateUrl: './usuario-autenticado.component.html',
	styleUrl: './usuario-autenticado.component.css'
})
export class UsuarioAutenticadoComponent {
	private readonly portletConfig = inject(PORTLET_CONFIG);

	readonly usuario = computed(() => this.portletConfig.usuario);
	readonly autenticado = computed(
		() =>
			Boolean(this.usuario()?.autenticado) &&
			Boolean(this.usuario()?.nome || this.usuario()?.email)
	);
	readonly iniciais = computed(() => {
		const nome = (this.usuario()?.nome ?? '').trim();
		if (!nome) {
			return 'U';
		}
		const partes = nome.split(/\s+/).filter(Boolean);
		if (partes.length === 1) {
			return partes[0].slice(0, 2).toUpperCase();
		}
		return `${partes[0][0]}${partes[partes.length - 1][0]}`.toUpperCase();
	});
}
