import { InjectionToken } from '@angular/core';
import { PortletConfig } from '../models/server-metrics.model';

export const PORTLET_CONFIG = new InjectionToken<PortletConfig>('PORTLET_CONFIG', {
	providedIn: 'root',
	factory: () => ({
		obterMetricasUrl: '',
		pageToken: '',
		portletNamespace: '',
		usuario: {
			autenticado: false,
			nome: '',
			email: ''
		}
	})
});
