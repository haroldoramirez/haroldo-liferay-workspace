import { bootstrapApplication } from '@angular/platform-browser';
import { ApplicationRef, provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withHashLocation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { appRoutes } from './app/app.routes';
import {
	BRASIL_CENTRO_PADRAO,
	BRASIL_ZOOM_PADRAO,
	PortletConfig
} from './app/models/mapa-biogas.model';
import { PORTLET_CONFIG } from './app/tokens/portlet-config.token';

let appRef: ApplicationRef | null = null;
let isMounting = false;

function parseNumericAttr(value: string | null, fallback: number): number {
	if (!value) {
		return fallback;
	}
	const parsed = Number(value);
	return Number.isFinite(parsed) ? parsed : fallback;
}

async function mountAngularApp(config?: Partial<PortletConfig>) {
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector('app-mapa-biogas');

	if (!hostElement) {
		return;
	}

	const portletConfig: PortletConfig = {
		portletNamespace:
			config?.portletNamespace ||
			hostElement.getAttribute('data-portlet-namespace') ||
			'',
		listarPlantasUrl:
			config?.listarPlantasUrl ||
			hostElement.getAttribute('data-listar-plantas-url') ||
			'',
		googleMapsApiKey:
			config?.googleMapsApiKey ||
			hostElement.getAttribute('data-google-maps-api-key') ||
			'',
		defaultLat:
			config?.defaultLat ??
			parseNumericAttr(
				hostElement.getAttribute('data-default-lat'),
				BRASIL_CENTRO_PADRAO.lat
			),
		defaultLng:
			config?.defaultLng ??
			parseNumericAttr(
				hostElement.getAttribute('data-default-lng'),
				BRASIL_CENTRO_PADRAO.lng
			),
		defaultZoom:
			config?.defaultZoom ??
			parseNumericAttr(
				hostElement.getAttribute('data-default-zoom'),
				BRASIL_ZOOM_PADRAO
			)
	};

	isMounting = true;

	try {
		if (appRef) {
			appRef.destroy();
			appRef = null;
		}

		hostElement.innerHTML = '';

		appRef = await bootstrapApplication(AppComponent, {
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideRouter(appRoutes, withHashLocation()),
				{
					provide: PORTLET_CONFIG,
					useValue: portletConfig
				}
			]
		});
	} catch (err) {
		console.error('Erro ao inicializar Angular 21 no Mapa Biogás:', err);
	} finally {
		isMounting = false;
	}
}

(window as any).mountMapaBiogasPortlet = mountAngularApp;
