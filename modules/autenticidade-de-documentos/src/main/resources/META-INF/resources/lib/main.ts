import { bootstrapApplication } from '@angular/platform-browser';
import { provideZonelessChangeDetection, ApplicationRef } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withHashLocation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { appRoutes } from './app/app.routes';
import { PortletConfig } from './app/models/autenticidade.dto';
import { PORTLET_CONFIG } from './app/tokens/portlet-config.token';

let appRef: ApplicationRef | null = null;
let isMounting = false;

async function mountAngularApp(config?: Partial<PortletConfig>) {
	
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector('app-autenticidade-de-documentos');
	
	if (!hostElement) {
		return;
	}

	const portletConfig: PortletConfig = {
		
		validarDocumentoUrl:
			config?.validarDocumentoUrl ||
			hostElement.getAttribute('data-validar-documento-url') ||
			'',
		consultarIdentificadorUrl:
			config?.consultarIdentificadorUrl ||
			hostElement.getAttribute('data-consultar-identificador-url') ||
			'',
		portletNamespace:
			config?.portletNamespace ||
			hostElement.getAttribute('data-portlet-namespace') ||
			'',
		turnstileSiteKey:
			config?.turnstileSiteKey ||
			hostElement.getAttribute('data-turnstile-site-key') ||
			''
			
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
		console.error('Erro ao inicializar Angular 21:', err);
	} finally {
		isMounting = false;
	}
}

(window as any).mountAutenticidadeDeDocumentosPortlet = mountAngularApp;