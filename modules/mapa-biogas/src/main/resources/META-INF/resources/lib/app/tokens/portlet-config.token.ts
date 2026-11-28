import { InjectionToken } from '@angular/core';
import {
	BRASIL_CENTRO_PADRAO,
	BRASIL_ZOOM_PADRAO,
	PortletConfig
} from '../models/mapa-biogas.model';

export const PORTLET_CONFIG = new InjectionToken<PortletConfig>('PORTLET_CONFIG', {
	providedIn: 'root',
	factory: () => ({
		portletNamespace: '',
		listarPlantasUrl: '',
		googleMapsApiKey: '',
		defaultLat: BRASIL_CENTRO_PADRAO.lat,
		defaultLng: BRASIL_CENTRO_PADRAO.lng,
		defaultZoom: BRASIL_ZOOM_PADRAO
	})
});
