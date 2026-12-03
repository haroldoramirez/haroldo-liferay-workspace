import { InjectionToken } from '@angular/core';
import { PortletConfig } from '../models/relatorio-sorteio.dto';

export const PORTLET_CONFIG = new InjectionToken<PortletConfig>(
	'PORTLET_CONFIG',
	{
		providedIn: 'root',
		factory: () => ({
			consultarRelatorioUrl: '',
			exportarGanhadoresUrl: '',
			portletNamespace: ''
		})
	}
);
