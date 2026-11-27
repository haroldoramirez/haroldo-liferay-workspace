import { InjectionToken } from '@angular/core';
import { PortletConfig } from '../models/cadastro.dto';

export const PORTLET_CONFIG = new InjectionToken<PortletConfig>('PORTLET_CONFIG', {
	providedIn: 'root',
	factory: () => ({
		salvarCadastroUrl: '',
		obterEstadosUrl: '',
		portletNamespace: '',
		usuario: {
			autenticado: false,
			nome: '',
			email: ''
		}
	})
});
