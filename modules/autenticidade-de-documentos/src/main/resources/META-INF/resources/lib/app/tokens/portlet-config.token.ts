import { InjectionToken } from '@angular/core';
import { PortletConfig } from '../models/autenticidade.dto';

export const PORTLET_CONFIG = new InjectionToken<PortletConfig>('PORTLET_CONFIG', {
	providedIn: 'root',
	factory: () => ({
		validarDocumentoUrl: '',
		consultarIdentificadorUrl: '',
		portletNamespace: '',
		turnstileSiteKey: ''
	})
});