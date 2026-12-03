import { bootstrapApplication } from '@angular/platform-browser';
import { ApplicationRef, provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withHashLocation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { appRoutes } from './app/app.routes';
import { PortletConfig } from './app/models/relatorio-sorteio.dto';
import { PORTLET_CONFIG } from './app/tokens/portlet-config.token';

let appRef: ApplicationRef | null = null;
let isMounting = false;

async function mountAngularApp(config?: Partial<PortletConfig>) {
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector(
		'app-relatorio-sorteio-instantaneo'
	);
	if (!hostElement) {
		return;
	}

	const portletConfig: PortletConfig = {
		consultarRelatorioUrl:
			config?.consultarRelatorioUrl ||
			hostElement.getAttribute('data-consultar-relatorio-url') ||
			'',
		exportarGanhadoresUrl:
			config?.exportarGanhadoresUrl ||
			hostElement.getAttribute('data-exportar-ganhadores-url') ||
			'',
		portletNamespace:
			config?.portletNamespace ||
			hostElement.getAttribute('data-portlet-namespace') ||
			''
	};

	isMounting = true;

	try {
		if (appRef) {
			appRef.destroy();
			appRef = null;
		}

		// Garante que a tag <app-relatorio-sorteio-instantaneo> esteja limpa no DOM antes do bootstrap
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

// Apenas expõe a função no window (NÃO chame mountAngularApp() aqui no final)
(window as any).mountRelatorioSorteioInstantaneoPortlet = mountAngularApp;
